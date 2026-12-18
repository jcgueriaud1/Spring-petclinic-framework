import { useForm } from '@vaadin/hilla-react-form';
import { Button } from '@vaadin/react-components/Button.js';
import { ComboBox } from '@vaadin/react-components/ComboBox.js';
import { DatePicker } from '@vaadin/react-components/DatePicker.js';
import { FormItem } from '@vaadin/react-components/FormItem.js';
import { FormLayout } from '@vaadin/react-components/FormLayout.js';
import { HorizontalLayout } from '@vaadin/react-components/HorizontalLayout.js';
import { TextField } from '@vaadin/react-components/TextField.js';
import { useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router';
import { OwnerService } from 'Frontend/generated/endpoints.js';
import type OwnerDetails from 'Frontend/generated/org/springframework/samples/petclinic/owner/OwnerService/OwnerDetails.js';
import PetFormModel from 'Frontend/generated/org/springframework/samples/petclinic/owner/OwnerService/PetFormModel.js';
import { isoDates, Label, notify } from 'Frontend/components/ui.js';

const FIELD = { width: '320px' };

/** Adds a pet to an owner (`pet-edit/{owner}/new`) or edits one. */
export default function PetEditorView() {
  const params = useParams();
  const ownerId = Number(params.ownerId);
  const petId = params.petId === 'new' ? undefined : Number(params.petId);
  const navigate = useNavigate();
  const [owner, setOwner] = useState<OwnerDetails | null>();
  const [types, setTypes] = useState<string[]>([]);
  const { model, field, read, submit } = useForm(PetFormModel, {
    onSubmit: async (pet) => {
      await OwnerService.savePet(ownerId, pet);
      notify(petId === undefined ? 'New Pet has been Added' : 'Pet details has been edited');
      navigate(`/owner/${ownerId}`);
    },
  });

  useEffect(() => {
    Promise.all([OwnerService.petTypes(), OwnerService.get(ownerId)]).then(([petTypes, owner]) => {
      setTypes(petTypes);
      setOwner(owner ?? null);
    });
  }, [ownerId, petId]);

  // the form shows once the types and the pet are in: the combo box gets its items before its value
  useEffect(() => {
    const pet = owner?.pets.find((p) => p.id === petId);
    if (pet) {
      read({ id: pet.id, name: pet.name, birthDate: pet.birthDate, type: pet.type });
    }
  }, [owner]);

  if (owner === undefined) {
    return null;
  }
  if (owner === null) {
    throw new Error(`Owner not found with id: ${ownerId}`);
  }
  return (
    <>
      <Label className="pc-title">{petId === undefined ? 'New Pet' : 'Edit Pet'}</Label>
      <FormLayout
        style={{ maxWidth: '320px' }}
        responsiveSteps={[{ minWidth: '0', columns: 1 }]}
        onKeyDown={(e) => e.key === 'Enter' && submit()}
      >
        <FormItem>
          <label slot="label">Owner</label>
          <Label id="pet-owner">
            {owner.firstName} {owner.lastName}
          </Label>
        </FormItem>
        <TextField id="name" label="Name" autofocus style={FIELD} {...field(model.name)} />
        <DatePicker id="birthDate" label="Birth Date" placeholder="yyyy-MM-dd" i18n={isoDates as any} {...field(model.birthDate)} />
        <ComboBox id="type" label="Type" items={types} {...field(model.type)} />
        <HorizontalLayout theme="spacing">
          <Button theme="primary" id="save-pet" onClick={submit}>
            {petId === undefined ? 'Add Pet' : 'Update Pet'}
          </Button>
          <Button onClick={() => navigate(`/owner/${ownerId}`)}>Cancel</Button>
        </HorizontalLayout>
      </FormLayout>
    </>
  );
}
