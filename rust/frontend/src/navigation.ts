/**
 * A button with `data-href` opens that page, as the Flow application's buttons navigate (Navigation.go): the server
 * renders each view, so a navigation is a page load.
 */
export function bindNavigation(root: Document): void {
  root.addEventListener('click', (event) => {
    const button = (event.target as Element | null)?.closest<HTMLElement>('vaadin-button[data-href]');
    if (button && !button.hasAttribute('disabled')) {
      window.location.assign(button.dataset.href!);
    }
  });
}
