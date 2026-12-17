import { Notification } from '@vaadin/notification';

const KEY = 'petclinic.notification';

/**
 * Shows `text` on the next page this tab opens. A save opens another page, where the Flow application's
 * notification shows (Notifications.tray): the server renders each view, so the text waits in the session storage.
 */
export function notifyOnNextPage(text: string): void {
  sessionStorage.setItem(KEY, text);
}

/** Shows the notification a save left for this page, as the Flow application's tray notification. */
export function showNotificationLeftForThisPage(): void {
  const text = sessionStorage.getItem(KEY);
  if (text !== null) {
    sessionStorage.removeItem(KEY);
    Notification.show(text, { duration: 3000, position: 'bottom-end' });
  }
}
