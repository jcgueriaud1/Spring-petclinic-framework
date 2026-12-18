import { useForm } from '@vaadin/hilla-react-form';
import { Button } from '@vaadin/react-components/Button.js';
import { FormLayout } from '@vaadin/react-components/FormLayout.js';
import { HorizontalLayout } from '@vaadin/react-components/HorizontalLayout.js';
import { TextField } from '@vaadin/react-components/TextField.js';
import { useEffect } from 'react';
import { useNavigate, useParams } from 'react-router';
import { OwnerService } from 'Frontend/generated/endpoints.js';
import OwnerFormModel from 'Frontend/generated/org/springframework/samples/petclinic/owner/OwnerService/OwnerFormModel.js';
import { Label, notify } from 'Frontend/components/ui.js';

const FIELD = { width: '320px' };

/** Adds an owner (`owner-edit/new`) or edits one. The model checks the fields' constraints, then the service. */
export default function OwnerEditorView() {
  const param = useParams().id;
  const id = param === 'new' ? undefined : Number(param);
  const navigate = useNavigate();
  const { model, field, read, submit } = useForm(OwnerFormModel, {
    onSubmit: async (owner) => {
      const saved = await OwnerService.save(owner);
      notify(id === undefined ? 'New Owner Created' : 'Owner Values Updated');
      navigate(`/owner/${saved}`);
    },
  });

  useEffect(() => {
    if (id !== undefined) {
      OwnerService.get(id).then((owner) => read(owner));
    }
  }, [id]);

  return (
    <>
      <Label className="pc-title">Owner</Label>
      <FormLayout
        style={{ maxWidth: '320px' }}
        responsiveSteps={[{ minWidth: '0', columns: 1 }]}
        onKeyDown={(e) => e.key === 'Enter' && submit()}
      >
        <TextField id="firstName" label="First Name" autofocus style={FIELD} {...field(model.firstName)} />
        <TextField id="lastName" label="Last Name" style={FIELD} {...field(model.lastName)} />
        <TextField id="address" label="Address" style={FIELD} {...field(model.address)} />
        <TextField id="city" label="City" style={FIELD} {...field(model.city)} />
        <TextField id="telephone" label="Telephone" style={FIELD} {...field(model.telephone)} />
        <HorizontalLayout theme="spacing">
          <Button theme="primary" id="save-owner" onClick={submit}>
            {id === undefined ? 'Add Owner' : 'Update Owner'}
          </Button>
          <Button onClick={() => navigate(id === undefined ? '/owners' : `/owner/${id}`)}>Cancel</Button>
        </HorizontalLayout>
      </FormLayout>
    </>
  );
}
