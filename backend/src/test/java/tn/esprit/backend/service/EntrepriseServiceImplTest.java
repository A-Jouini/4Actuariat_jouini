package tn.esprit.backend.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.esprit.backend.entity.Entreprise;
import tn.esprit.backend.exception.ResourceNotFoundException;
import tn.esprit.backend.repository.EntrepriseRepository;
import tn.esprit.backend.service.impl.EntrepriseServiceImpl;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EntrepriseServiceImplTest {

    @Mock EntrepriseRepository repository;
    @InjectMocks EntrepriseServiceImpl service;

    @Test
    void addSavesAndReturnsTheEntreprise() {
        Entreprise entreprise = Entreprise.builder().nom("ESPRIT").build();
        when(repository.save(entreprise)).thenReturn(entreprise);
        assertThat(service.addEntreprise(entreprise)).isSameAs(entreprise);
    }

    @Test
    void updateCopiesTheNewValues() {
        Entreprise existing = Entreprise.builder().id(1L).nom("Ancien").adresse("Tunis").build();
        when(repository.findById(1L)).thenReturn(Optional.of(existing));
        when(repository.save(existing)).thenReturn(existing);

        Entreprise result = service.updateEntreprise(
                Entreprise.builder().id(1L).nom("Nouveau").adresse("Ariana").build());

        assertThat(result.getNom()).isEqualTo("Nouveau");
        assertThat(result.getAdresse()).isEqualTo("Ariana");
    }

    @Test
    void updateOfUnknownIdFailsWithoutSaving() {
        when(repository.findById(99L)).thenReturn(Optional.empty());
        Entreprise unknown = Entreprise.builder().id(99L).build();
        assertThatThrownBy(() -> service.updateEntreprise(unknown)).isInstanceOf(ResourceNotFoundException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void getUnknownIdFails() {
        when(repository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.getEntrepriseById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Entreprise introuvable (id=99)");
    }

    @Test
    void getAllReturnsEverything() {
        List<Entreprise> all = List.of(new Entreprise(), new Entreprise());
        when(repository.findAll()).thenReturn(all);
        assertThat(service.getAllEntreprises()).isEqualTo(all);
    }

    @Test
    void deleteDelegatesToTheRepository() {
        service.deleteEntreprise(1L);
        verify(repository).deleteById(1L);
    }
}
