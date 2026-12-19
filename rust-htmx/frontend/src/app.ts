// The browser side of every view: the Vaadin web components the pages use, with the Lumo theme, as the Flow
// application loads them (@StyleSheet(Lumo.STYLESHEET)), and the behaviour the pages declare with data- attributes.
// htmx swaps each page the user opens into the current one, so all of this is loaded once.
import '@vaadin/vaadin-lumo-styles/lumo.css';
import '@vaadin/button';
import '@vaadin/combo-box';
import '@vaadin/date-picker';
import '@vaadin/form-layout';
import '@vaadin/form-layout/vaadin-form-item.js';
import '@vaadin/grid';
import '@vaadin/grid/vaadin-grid-sorter.js';
import '@vaadin/horizontal-layout';
import '@vaadin/icon';
import '@vaadin/icons';
import '@vaadin/notification';
import '@vaadin/text-field';
import '@vaadin/vertical-layout';

import htmx from 'htmx.org';
import { countHtmxRequests } from './busy';
import { useIsoDates } from './dates';
import { bindForms } from './forms';
import { bindGrids } from './grids';
import { bindNavigation } from './navigation';
import { showNotificationLeftForThisPage } from './notifications';
import { bindOwnerSearch } from './owners';
import { applyProps } from './props';
import { bindShortcuts } from './shortcuts';

// The error and not-found pages come with a 500 or a 404: htmx swaps them in like any other page
htmx.config.responseHandling = [{ code: '...', swap: true }];
htmx.config.defaultSettleDelay = 0;
// Back and forward fetch the page again: a stored copy of the HTML would lack what the scripts set up
htmx.config.historyCacheSize = 0;

// Once per page load: listeners on the document
countHtmxRequests(document);
bindNavigation(document);
bindShortcuts(document);

// On the first page, and on each page htmx swaps in
htmx.onLoad((content) => {
  const root = content as Element;
  applyProps(root);
  useIsoDates(root);
  bindGrids(root);
  bindForms(root);
  bindOwnerSearch(root);
  showNotificationLeftForThisPage();
});
