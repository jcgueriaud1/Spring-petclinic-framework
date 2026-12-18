import { Button } from '@vaadin/react-components/Button.js';
import { Grid } from '@vaadin/react-components/Grid.js';
import { GridColumn } from '@vaadin/react-components/GridColumn.js';
import { GridSorter } from '@vaadin/react-components/GridSorter.js';
import { HorizontalLayout } from '@vaadin/react-components/HorizontalLayout.js';
import { Icon } from '@vaadin/react-components/Icon.js';
import { TextField } from '@vaadin/react-components/TextField.js';
import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router';
import { OwnerService } from 'Frontend/generated/endpoints.js';
import type OwnerRow from 'Frontend/generated/org/springframework/samples/petclinic/owner/OwnerService/OwnerRow.js';
import { Label } from 'Frontend/components/ui.js';

/** Up to this many rows, then the grid scrolls, as the Flow application's owners grid. */
const MAX_ROWS = 10;

export default function FindOwnersView() {
  const navigate = useNavigate();
  const [lastName, setLastName] = useState('');
  const [owners, setOwners] = useState<OwnerRow[]>([]);
  const [error, setError] = useState<string>();

  useEffect(() => {
    OwnerService.find('').then(setOwners);
  }, []);

  async function search() {
    const found = await OwnerService.find(lastName);
    if (found.length === 1) {
      navigate(`/owner/${found[0].id}`);
      return;
    }
    setError(found.length === 0 ? 'has not been found' : undefined);
    setOwners(found);
  }

  const scrolls = owners.length > MAX_ROWS;
  return (
    <>
      <Label className="pc-title">Find Owners</Label>
      <HorizontalLayout theme="spacing" style={{ alignItems: 'baseline' }}>
        <TextField
          id="lastName"
          label="Last name"
          placeholder="e.g. Davis"
          autofocus
          manualValidation
          style={{ width: '280px' }}
          value={lastName}
          invalid={error !== undefined}
          errorMessage={error}
          onValueChanged={(e) => setLastName(e.detail.value)}
          onKeyDown={(e) => e.key === 'Enter' && search()}
        />
        <Button theme="primary" id="find-owner" onClick={search}>
          <Icon icon="vaadin:search" slot="prefix" />
          Find Owner
        </Button>
        <Button id="add-owner" onClick={() => navigate('/owner-edit/new')}>
          <Icon icon="vaadin:plus" slot="prefix" />
          Add Owner
        </Button>
      </HorizontalLayout>
      <Grid
        id="owners-grid"
        items={owners}
        multiSortPriority="prepend"
        allRowsVisible={!scrolls}
        style={{ width: '100%', height: scrolls ? `calc(var(--lumo-size-xl) * ${MAX_ROWS + 1})` : undefined }}
        onDoubleClick={(e) => {
          const item = (e.currentTarget as any).getEventContext(e.nativeEvent).item as OwnerRow | undefined;
          if (item) {
            navigate(`/owner/${item.id}`);
          }
        }}
      >
        <GridColumn<OwnerRow>
          path="sortName"
          header={<GridSorter path="sortName">Name</GridSorter>}
          renderer={({ item }) => (
            <Button className="pc-link" theme="tertiary-inline" onClick={() => navigate(`/owner/${item.id}`)}>
              {item.name}
            </Button>
          )}
        />
        <GridColumn<OwnerRow> path="address" header="Address" />
        <GridColumn<OwnerRow> path="city" header="City" />
        <GridColumn<OwnerRow> path="telephone" header="Telephone" />
        <GridColumn<OwnerRow> path="pets" header="Pets" />
      </Grid>
    </>
  );
}
