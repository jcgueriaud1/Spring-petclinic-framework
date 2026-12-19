import htmx from 'htmx.org';

/**
 * Opens a page without reloading: htmx fetches it, swaps its `#outlet` for the current one and pushes the URL, as a
 * button with `hx-get` does (see templates/layout.html). For the navigations that code starts: a save, a search
 * with one match, a grid's link.
 */
export function go(url: string): Promise<void> {
  return htmx.ajax('get', url, {
    source: document.body,
    target: '#outlet',
    select: '#outlet',
    swap: 'outerHTML show:window:top',
    push: url,
  });
}

/** A button with `data-href`, as the grids render their links, opens that page with {@link go}. */
export function bindNavigation(root: Document): void {
  root.addEventListener('click', (event) => {
    const button = (event.target as Element | null)?.closest<HTMLElement>('vaadin-button[data-href]');
    if (button && !button.hasAttribute('disabled')) {
      go(button.dataset.href!);
    }
  });
}
