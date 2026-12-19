import { whileBusy } from './busy';
import { go } from './navigation';
import { notifyOnNextPage } from './notifications';

/** A Vaadin field: text field, date picker or combo box. */
type Field = HTMLElement & { value: string; invalid: boolean; errorMessage: string };

type Errors = Record<string, string>;

/**
 * The forms (`[data-form]`): their fields (`[data-field="name"]`) and their save button (`[data-submit]`). The server
 * validates (see src/web/forms.rs): a field when the user leaves it changed, as the Flow application's Binder does;
 * every field when the user saves. A save the server accepts opens the page it names, with its notification.
 */
export function bindForms(root: ParentNode): void {
  for (const form of root.querySelectorAll<HTMLElement>('[data-form]')) {
    const fields = [...form.querySelectorAll<Field>('[data-field]')];
    const values = () => Object.fromEntries(fields.map((f) => [f.dataset.field!, f.value ?? '']));
    const show = (errors: Errors, only?: string) => {
      for (const field of fields) {
        if (only === undefined || field.dataset.field === only) {
          const message = errors[field.dataset.field!];
          field.invalid = message !== undefined;
          field.errorMessage = message ?? '';
        }
      }
    };
    const post = (body: object) =>
      fetch(window.location.pathname, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(body),
      });

    for (const field of fields) {
      field.addEventListener('change', () =>
        whileBusy(async () => {
          const name = field.dataset.field!;
          const response = await post({ values: values(), validate: name });
          if (response.ok) {
            show(((await response.json()) as { errors: Errors }).errors, name);
          }
        }),
      );
    }

    let saving = false;
    form.querySelector('[data-submit]')?.addEventListener('click', () => {
      if (saving) {
        return;
      }
      saving = true;
      whileBusy(async () => {
        try {
          const response = await post({ values: values() });
          if (response.status === 422) {
            show(((await response.json()) as { errors: Errors }).errors);
          } else if (response.ok) {
            const saved = (await response.json()) as { location: string; notification: string };
            notifyOnNextPage(saved.notification);
            await go(saved.location);
          } else {
            // the view failed: its page shows the error
            window.location.reload();
          }
        } finally {
          saving = false;
        }
      });
    });
  }
}
