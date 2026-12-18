import { Button } from '@vaadin/react-components/Button.js';
import { FormItem } from '@vaadin/react-components/FormItem.js';
import { FormLayout } from '@vaadin/react-components/FormLayout.js';
import { Grid } from '@vaadin/react-components/Grid.js';
import { GridColumn } from '@vaadin/react-components/GridColumn.js';
import { HorizontalLayout } from '@vaadin/react-components/HorizontalLayout.js';
import { Icon } from '@vaadin/react-components/Icon.js';
import { VerticalLayout } from '@vaadin/react-components/VerticalLayout.js';
import { useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router';
import { OwnerService } from 'Frontend/generated/endpoints.js';
import type OwnerDetails from 'Frontend/generated/org/springframework/samples/petclinic/owner/OwnerService/OwnerDetails.js';
import type VisitRow from 'Frontend/generated/org/springframework/samples/petclinic/owner/OwnerService/VisitRow.js';
import { Label, ONE_COLUMN } from 'Frontend/components/ui.js';

export default function OwnerDetailsView() {
  const id = Number(useParams().id);
  const navigate = useNavigate();
  const [owner, setOwner] = useState<OwnerDetails | null>();

  useEffect(() => {
    OwnerService.get(id).then((found) => setOwner(found ?? null));
  }, [id]);

  if (owner === undefined) {
    return null;
  }
  if (owner === null) {
    throw new Error(`Owner not found with id: ${id}`);
  }
  return (
    <>
      <Label className="pc-title">Owner Information</Label>
      <FormLayout className="pc-info" responsiveSteps={ONE_COLUMN}>
        <FormItem>
          <label slot="label">Name</label>
          <Label id="owner-name">
            <b>
              {owner.firstName} {owner.lastName}
            </b>
          </Label>
        </FormItem>
        <FormItem>
          <label slot="label">Address</label>
          <Label id="owner-address">{owner.address}</Label>
        </FormItem>
        <FormItem>
          <label slot="label">City</label>
          <Label id="owner-city">{owner.city}</Label>
        </FormItem>
        <FormItem>
          <label slot="label">Telephone</label>
          <Label id="owner-telephone">{owner.telephone}</Label>
        </FormItem>
      </FormLayout>
      <HorizontalLayout theme="spacing">
        <Button id="edit-owner" onClick={() => navigate(`/owner-edit/${owner.id}`)}>
          <Icon icon="vaadin:edit" slot="prefix" />
          Edit Owner
        </Button>
        <Button theme="primary" id="add-pet" onClick={() => navigate(`/pet-edit/${owner.id}/new`)}>
          <Icon icon="vaadin:plus" slot="prefix" />
          Add New Pet
        </Button>
      </HorizontalLayout>
      <Label className="pc-subtitle">Pets and Visits</Label>
      {owner.pets.length === 0 && <Label className="pc-muted">This owner has no pets yet.</Label>}
      {owner.pets.map((pet) => (
        <div className="pc-card" id={`pet-${pet.id}`} key={pet.id} style={{ width: '100%' }}>
          <HorizontalLayout theme="spacing" style={{ width: '100%' }}>
            <FormLayout style={{ width: '280px' }} responsiveSteps={ONE_COLUMN}>
              <FormItem>
                <label slot="label">Name</label>
                <Label>
                  <b>{pet.name}</b>
                </Label>
              </FormItem>
              <FormItem>
                <label slot="label">Birth Date</label>
                <Label>{pet.birthDate}</Label>
              </FormItem>
              <FormItem>
                <label slot="label">Type</label>
                <Label>{pet.type}</Label>
              </FormItem>
            </FormLayout>
            <VerticalLayout theme="spacing" style={{ width: '100%', flexGrow: 1 }}>
              {pet.visits.length > 0 ? (
                <Grid items={pet.visits} allRowsVisible multiSortPriority="prepend" style={{ width: '100%' }}>
                  <GridColumn<VisitRow> path="date" header="Visit Date" width="140px" flexGrow={0} />
                  <GridColumn<VisitRow> path="description" header="Description" />
                </Grid>
              ) : (
                <Label className="pc-muted">No visits yet.</Label>
              )}
              <HorizontalLayout theme="spacing">
                <Button theme="tertiary-inline small" onClick={() => navigate(`/pet-edit/${owner.id}/${pet.id}`)}>
                  Edit Pet
                </Button>
                <Button theme="tertiary-inline small" onClick={() => navigate(`/visit-new/${owner.id}/${pet.id}`)}>
                  Add Visit
                </Button>
              </HorizontalLayout>
            </VerticalLayout>
          </HorizontalLayout>
        </div>
      ))}
    </>
  );
}
