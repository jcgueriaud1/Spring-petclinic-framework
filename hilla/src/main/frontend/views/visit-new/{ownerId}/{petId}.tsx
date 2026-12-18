import { useForm } from '@vaadin/hilla-react-form';
import { Button } from '@vaadin/react-components/Button.js';
import { DatePicker } from '@vaadin/react-components/DatePicker.js';
import { FormLayout } from '@vaadin/react-components/FormLayout.js';
import { Grid } from '@vaadin/react-components/Grid.js';
import { GridColumn } from '@vaadin/react-components/GridColumn.js';
import { HorizontalLayout } from '@vaadin/react-components/HorizontalLayout.js';
import { TextField } from '@vaadin/react-components/TextField.js';
import { useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router';
import { OwnerService } from 'Frontend/generated/endpoints.js';
import type PetDetails from 'Frontend/generated/org/springframework/samples/petclinic/owner/OwnerService/PetDetails.js';
import type VisitRow from 'Frontend/generated/org/springframework/samples/petclinic/owner/OwnerService/VisitRow.js';
import VisitFormModel from 'Frontend/generated/org/springframework/samples/petclinic/owner/OwnerService/VisitFormModel.js';
import { isoDates, Label, notify, today } from 'Frontend/components/ui.js';

type PetRow = { name: string; birthDate: string; type: string; owner: string };

/** Books a visit for an owner's pet (`visit-new/{owner}/{pet}`), above the pet's previous visits. */
export default function VisitEditorView() {
  const params = useParams();
  const ownerId = Number(params.ownerId);
  const petId = Number(params.petId);
  const navigate = useNavigate();
  const [pet, setPet] = useState<PetRow[]>([]);
  const [visits, setVisits] = useState<VisitRow[]>([]);
  const { model, field, read, submit } = useForm(VisitFormModel, {
    onSubmit: async (visit) => {
      await OwnerService.addVisit(petId, visit);
      notify('Your visit has been booked');
      navigate(`/owner/${ownerId}`);
    },
  });

  useEffect(() => {
    read({ date: today(), description: '' });
    OwnerService.get(ownerId).then((owner) => {
      const found: PetDetails | undefined = owner?.pets.find((p) => p.id === petId);
      if (owner && found) {
        setPet([
          {
            name: found.name,
            birthDate: found.birthDate,
            type: found.type,
            owner: `${owner.firstName} ${owner.lastName}`,
          },
        ]);
        setVisits(found.visits);
      }
    });
  }, [ownerId, petId]);

  return (
    <>
      <Label className="pc-title">New Visit</Label>
      <Label className="pc-subtitle">Pet</Label>
      <Grid items={pet} allRowsVisible multiSortPriority="prepend" style={{ width: '100%' }}>
        <GridColumn<PetRow> path="name" header="Name" />
        <GridColumn<PetRow> path="birthDate" header="Birth Date" />
        <GridColumn<PetRow> path="type" header="Type" />
        <GridColumn<PetRow> path="owner" header="Owner" />
      </Grid>
      <FormLayout style={{ maxWidth: '420px' }} responsiveSteps={[{ minWidth: '0', columns: 1 }]}>
        <DatePicker id="date" label="Date" i18n={isoDates as any} {...field(model.date)} />
        <TextField id="description" label="Description" autofocus style={{ width: '420px' }} {...field(model.description)} />
        <HorizontalLayout theme="spacing">
          <Button theme="primary" id="save-visit" onClick={submit}>
            Add Visit
          </Button>
          <Button onClick={() => navigate(`/owner/${ownerId}`)}>Cancel</Button>
        </HorizontalLayout>
      </FormLayout>
      <Label className="pc-subtitle">Previous Visits</Label>
      <Grid items={visits} allRowsVisible multiSortPriority="prepend" style={{ width: '100%' }}>
        <GridColumn<VisitRow> path="date" header="Date" width="140px" flexGrow={0} />
        <GridColumn<VisitRow> path="description" header="Description" />
      </Grid>
    </>
  );
}
