/**
 * Sets the properties a `data-props` attribute holds, as JSON, on its element: what Flow sets from the server and
 * HTML attributes can't say, such as a form layout's responsive steps or a combo box's items. In the JSON's order:
 * a combo box's items before its value.
 */
export function applyProps(root: ParentNode): void {
  for (const element of root.querySelectorAll<HTMLElement>('[data-props]')) {
    Object.assign(element, JSON.parse(element.dataset.props!));
  }
}
