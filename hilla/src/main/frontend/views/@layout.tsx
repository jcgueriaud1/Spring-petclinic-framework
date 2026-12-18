import '@vaadin/icons';
import { Button } from '@vaadin/react-components/Button.js';
import { Icon } from '@vaadin/react-components/Icon.js';
import { VerticalLayout } from '@vaadin/react-components/VerticalLayout.js';
import { Component, type ReactNode } from 'react';
import { Outlet, useLocation, useNavigate } from 'react-router';
import { Label } from 'Frontend/components/ui.js';

const NAV = [
  { caption: 'Home', icon: 'home', path: '' },
  { caption: 'Find owners', icon: 'search', path: 'owners' },
  { caption: 'Veterinarians', icon: 'list', path: 'vets' },
  { caption: 'Error', icon: 'warning', path: 'oups' },
];

/** The navigation bar section of a view: the owner screens, and unknown paths, are all under "Find owners". */
function section(pathname: string): string {
  const view = pathname.split('/')[1] ?? '';
  return ['', 'vets', 'oups'].includes(view) ? view : 'owners';
}

/** The error view, for a view that fails to render (MainLayout and ErrorView in the Flow application). */
class ErrorBoundary extends Component<{ children: ReactNode }, { error?: Error }> {
  state: { error?: Error } = {};

  static getDerivedStateFromError(error: Error) {
    return { error };
  }

  render() {
    if (!this.state.error) {
      return this.props.children;
    }
    return (
      <>
        <Label className="pc-title">Something happened...</Label>
        <Label className="pc-error-message" id="error-message">
          {this.state.error.message}
        </Label>
        <img className="pc-error-image" src="/img/pets.svg" alt="" style={{ alignSelf: 'center', width: '240px' }} />
      </>
    );
  }
}

/** The PetClinic navbar above every view, as the Flow application's MainLayout. */
export default function MainLayout() {
  const location = useLocation();
  const navigate = useNavigate();
  const active = section(location.pathname);
  return (
    <div className="pc-root" style={{ width: '100%', height: '100%' }}>
      <div className="pc-navbar">
        <Label className="pc-brand">
          <Icon icon="vaadin:heart" />
          <span> Pet</span>
          <b>Clinic</b>
        </Label>
        <div className="pc-nav-items">
          {NAV.map((item) => (
            <Button
              key={item.path}
              id={`nav-${item.path || 'home'}`}
              className={item.path === active ? 'pc-nav-item active' : 'pc-nav-item'}
              theme="tertiary"
              onClick={() => navigate(`/${item.path}`)}
            >
              <Icon icon={`vaadin:${item.icon}`} slot="prefix" />
              {item.caption}
            </Button>
          ))}
        </div>
      </div>
      <div className="pc-view-container">
        <div className="pc-page">
          <VerticalLayout className="pc-view" theme="spacing padding" style={{ width: '100%' }}>
            <ErrorBoundary key={location.pathname}>
              <Outlet />
            </ErrorBoundary>
          </VerticalLayout>
        </div>
      </div>
    </div>
  );
}
