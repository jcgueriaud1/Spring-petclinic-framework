// The browser side of every view: the Vaadin web components the pages use, with the Lumo theme, as the Flow
// application loads them (@StyleSheet(Lumo.STYLESHEET)), and the behaviour the pages declare with data- attributes.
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

import { useIsoDates } from './dates';
import { bindForms } from './forms';
import { bindGrids } from './grids';
import { bindNavigation } from './navigation';
import { showNotificationLeftForThisPage } from './notifications';
import { bindOwnerSearch } from './owners';
import { applyProps } from './props';
import { bindShortcuts } from './shortcuts';

applyProps(document);
useIsoDates(document);
bindGrids(document);
bindForms(document);
bindOwnerSearch(document);
bindNavigation(document);
bindShortcuts(document);
showNotificationLeftForThisPage();
