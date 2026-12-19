interface FlowClient {
  pending: number;
}

/** The client the page's first script registers, which the UI tests' driver reads (see templates/layout.html). */
function client(): FlowClient {
  return (window as any).Vaadin.Flow.clients.petclinic as FlowClient;
}

/**
 * Runs work that talks to the server, the page counting as busy until it ends, so that the UI tests wait for it as
 * they wait for a Flow round trip. Every fetch a view makes, and what it does with the answer, goes through here.
 */
export async function whileBusy<T>(work: () => Promise<T>): Promise<T> {
  client().pending++;
  try {
    return await work();
  } finally {
    client().pending--;
  }
}

/** htmx's requests count as busy too: from the request until the swapped page has been set up and drawn. */
export function countHtmxRequests(root: Document): void {
  root.addEventListener('htmx:beforeRequest', () => client().pending++);
  root.addEventListener('htmx:afterRequest', () =>
    requestAnimationFrame(() => setTimeout(() => client().pending--)),
  );
}
