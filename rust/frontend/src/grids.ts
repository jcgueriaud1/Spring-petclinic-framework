import type { Grid } from '@vaadin/grid';
import type { GridColumn } from '@vaadin/grid/vaadin-grid-column.js';

type Item = Record<string, unknown>;

/**
 * Fills each `<vaadin-grid data-items="id">` with the JSON items of the `<script type="application/json" id="id">`
 * element the server rendered. A column with `data-text="key"` shows the item's `key` rather than its `path`: the
 * Flow grids sort some columns by another value than the one they show. A column with `data-sorter="Caption"` sorts
 * by its `path`, its header a `<vaadin-grid-sorter>` with that caption, as Flow renders a sortable column's header
 * (not a `<vaadin-grid-sort-column>`, which the UI tests' grid access doesn't take for a column).
 */
export function bindGrids(root: ParentNode): void {
  for (const grid of root.querySelectorAll<Grid<Item>>('vaadin-grid[data-items]')) {
    const source = document.getElementById(grid.dataset.items!);
    if (!source) {
      throw new Error(`No items for the grid ${grid.id}: no element with the id ${grid.dataset.items}`);
    }
    for (const column of grid.querySelectorAll<GridColumn<Item>>('[data-text]')) {
      const key = column.dataset.text!;
      column.renderer = (cell, _column, model) => {
        cell.textContent = String(model.item[key] ?? '');
      };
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
    grid.items = JSON.parse(source.textContent ?? '[]') as Item[];
  }
}
