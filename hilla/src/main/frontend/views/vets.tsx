import { Grid } from '@vaadin/react-components/Grid.js';
import { GridColumn } from '@vaadin/react-components/GridColumn.js';
import { GridSorter } from '@vaadin/react-components/GridSorter.js';
import { useEffect, useState } from 'react';
import { VetService } from 'Frontend/generated/endpoints.js';
import type VetRow from 'Frontend/generated/org/springframework/samples/petclinic/vet/VetService/VetRow.js';
import { Label } from 'Frontend/components/ui.js';

export default function VetsView() {
  const [vets, setVets] = useState<VetRow[]>([]);
  useEffect(() => {
    VetService.list().then(setVets);
  }, []);
  return (
    <>
      <Label className="pc-title">Veterinarians</Label>
      <Grid id="vets-grid" items={vets} allRowsVisible multiSortPriority="prepend" style={{ width: '100%' }}>
        {/* a sorter in the header, as Flow renders a sortable column: sorted by last name */}
        <GridColumn<VetRow>
          path="sortName"
          header={<GridSorter path="sortName">Name</GridSorter>}
          renderer={({ item }) => item.name}
        />
        <GridColumn<VetRow> path="specialties" header="Specialties" />
      </Grid>
    </>
  );
}
