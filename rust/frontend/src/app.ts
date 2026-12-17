// The browser side of every view: the Vaadin web components the pages use, with the Lumo theme, as the Flow
// application loads them (@StyleSheet(Lumo.STYLESHEET)), and the behaviour the pages declare with data- attributes.
import '@vaadin/vaadin-lumo-styles/lumo.css';
import '@vaadin/button';
import '@vaadin/grid';
import '@vaadin/grid/vaadin-grid-sorter.js';
import '@vaadin/icon';
import '@vaadin/icons';
import '@vaadin/vertical-layout';

import { bindGrids } from './grids';
import { bindNavigation } from './navigation';

bindNavigation(document);
bindGrids(document);
