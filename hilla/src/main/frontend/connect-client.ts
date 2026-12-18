import { ConnectClient, type MiddlewareContext, type MiddlewareNext } from '@vaadin/hilla-frontend';

/**
 * A Flow client entry, which the UI tests' driver reads to wait for the server after each action: it waits while a
 * client is active. Hilla registers none; this one is active while a service call is in flight and until the page
 * has rendered its answer.
 */
const busy = { pending: 0, isActive: () => busy.pending > 0 };
const vaadin = ((window as any).Vaadin ??= {});
vaadin.Flow ??= {};
vaadin.Flow.clients ??= {};
vaadin.Flow.clients.petclinic = busy;

const client = new ConnectClient({
  prefix: 'connect',
  middlewares: [
    async (context: MiddlewareContext, next: MiddlewareNext) => {
      busy.pending++;
      try {
        return await next(context);
      } finally {
        // React renders the answer after the call returns: stay busy until the next frame
        requestAnimationFrame(() => setTimeout(() => busy.pending--));
      }
    },
  ],
});

export default client;
