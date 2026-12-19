import type { Grid } from '@vaadin/grid';
import type { TextField } from '@vaadin/text-field';
import { whileBusy } from './busy';
import { setGridItems } from './grids';
import { go } from './navigation';

interface Search {
  owners: { href: string }[];
  error: string | null;
}

/**
 * Find owners: the Find Owner button (`data-search`, the search's URL) searches the last name and shows the owners
 * it matches in the grid, or the field's error when none; it opens the owner when one matches (FindOwnersView).
 */
export function bindOwnerSearch(root: ParentNode): void {
  const button = root.querySelector<HTMLElement>('#find-owner[data-search]');
  const field = root.querySelector<TextField>('#lastName');
  const grid = root.querySelector<Grid>('#owners-grid');
  if (!button || !field || !grid) {
    return;
  }
  button.addEventListener('click', () =>
    whileBusy(async () => {
      const url = `${button.dataset.search}?lastName=${encodeURIComponent(field.value)}`;
      const search = (await (await fetch(url)).json()) as Search;
      field.invalid = search.error !== null;
      field.errorMessage = search.error ?? '';
      if (search.owners.length === 1) {
        await go(search.owners[0].href);
        return;
      }
      setGridItems(grid, search.owners);
    }),
  );
}
