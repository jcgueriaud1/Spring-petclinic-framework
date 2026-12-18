import { Button } from '@vaadin/react-components/Button.js';
import { useNavigate, useParams } from 'react-router';
import { Label } from 'Frontend/components/ui.js';

/** Any other path (NotFoundView in the Flow application). */
export default function NotFoundView() {
  const path = useParams()['*'] ?? '';
  const navigate = useNavigate();
  return (
    <>
      <Label className="pc-title">Page not found</Label>
      <Label>There is no page called "{path}".</Label>
      <Button className="pc-link" theme="tertiary-inline" onClick={() => navigate('/owners')}>
        Find owners
      </Button>
    </>
  );
}
