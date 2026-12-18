import { Label } from 'Frontend/components/ui.js';

export default function WelcomeView() {
  return (
    <>
      <Label className="pc-title">Welcome</Label>
      <Label className="pc-muted">A Spring Boot + Vaadin 8 take on the classic PetClinic sample.</Label>
      <img className="pc-welcome-image" src="/img/pets.svg" alt="" style={{ alignSelf: 'center', width: '420px' }} />
    </>
  );
}
