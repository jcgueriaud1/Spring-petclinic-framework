import type { Grid, GridItemModel } from '@vaadin/grid';
import type { GridColumn } from '@vaadin/grid/vaadin-grid-column.js';
import { go } from './navigation';

type Item = Record<string, unknown>;

/**
 * Fills each `<vaadin-grid data-items="id">` with the JSON items of the `<script type="application/json" id="id">`
 * element the server rendered. Columns:
 *
 * - `data-text="key"`: shows the item's `key` rather than its `path`; the Flow grids sort some columns by another
 *   value than the one they show;
 * - `data-link="key"`: shows it as a link button to the item's `key`, as the Flow application's owner names;
 * - `data-sorter="Caption"`: sorts by its `path`, its header a `<vaadin-grid-sorter>` with that caption, as Flow renders
 *   a sortable column's header (not a `<vaadin-grid-sort-column>`, which the UI tests' grid access doesn't take for a
 *   column).
 *
 * A grid with a link column opens an item's link on a double click. See {@link setGridItems} for `data-max-rows`.
 */
export function bindGrids(root: ParentNode): void {
  for (const grid of root.querySelectorAll<Grid<Item>>('vaadin-grid[data-items]')) {
    const source = document.getElementById(grid.dataset.items!);
    if (!source) {
      throw new Error(`No items for the grid ${grid.id}: no element with the id ${grid.dataset.items}`);
    }
    for (const column of grid.querySelectorAll<GridColumn<Item>>('[data-text], [data-link]')) {
      const textKey = column.dataset.text ?? column.path!;
      const linkKey = column.dataset.link;
      column.renderer = (cell, _column, model: GridItemModel<Item>) => {
        const text = String(model.item[textKey] ?? '');
        if (linkKey === undefined) {
          cell.textContent = text;
          return;
        }
        let link = cell.firstElementChild as HTMLElement | null;
        if (!link) {
          link = document.createElement('vaadin-button');
          link.setAttribute('theme', 'tertiary-inline');
          link.className = 'pc-link';
          cell.append(link);
        }
        link.textContent = text;
        link.dataset.href = String(model.item[linkKey]);
      };
      if (linkKey !== undefined) {
        grid.addEventListener('dblclick', (event) => {
          const item = grid.getEventContext(event).item;
          if (item) {
            go(String(item[linkKey]));
          }
        });
      }
    }
    for (const column of grid.querySelectorAll<GridColumn<Item>>('[data-sorter]')) {
      const caption = column.dataset.sorter!;
      column.headerRenderer = (cell) => {
        if (!cell.firstElementChild) {
          const sorter = document.createElement('vaadin-grid-sorter');
          sorter.path = column.path;
          sorter.textContent = caption;
          cell.append(sorter);
        }
      };
    }
    setGridItems(grid, JSON.parse(source.textContent ?? '[]') as Item[]);
  }
}

/**
 * Sets a grid's items. A grid with `data-max-rows="n"` shows up to n rows, then scrolls, as the Flow application's
 * owners grid: all its rows when there are no more, else n rows and the header.
 */
export function setGridItems<T>(grid: Grid<T>, items: T[]): void {
  grid.items = items;
  const max = Number(grid.dataset.maxRows);
  if (!max) {
    return;
  }
  if (items.length <= max) {
    grid.allRowsVisible = true;
    grid.style.removeProperty('height');
  } else {
    grid.allRowsVisible = false;
    grid.style.height = `calc(var(--lumo-size-xl) * ${max + 1})`;
  }
}
