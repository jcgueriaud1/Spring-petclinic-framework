/**
 * Enter clicks the page's `<vaadin-button data-shortcut="Enter">`, as the Flow application's
 * addClickShortcut(Key.ENTER), except while a field's drop-down is open, where Enter picks a value.
 */
export function bindShortcuts(root: Document): void {
  root.addEventListener('keydown', (event) => {
    if (event.key !== 'Enter' || event.defaultPrevented || event.isComposing) {
      return;
    }
    const target = event.target as (HTMLElement & { opened?: boolean }) | null;
    if (target?.opened || target?.localName === 'vaadin-button') {
      return;
    }
    const button = root.querySelector<HTMLElement>('vaadin-button[data-shortcut="Enter"]');
    if (button && !button.hasAttribute('disabled')) {
      button.click();
    }
  });
}
