package tn.esprit.backend.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.esprit.backend.entity.Entreprise;
import tn.esprit.backend.entity.Equipe;
import tn.esprit.backend.entity.Projet;
import tn.esprit.backend.exception.ResourceNotFoundException;
import tn.esprit.backend.repository.EntrepriseRepository;
import tn.esprit.backend.repository.EquipeRepository;
import tn.esprit.backend.repository.ProjetRepository;
import tn.esprit.backend.service.impl.EquipeServiceImpl;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EquipeServiceImplTest {

    @Mock EquipeRepository equipeRepository;
    @Mock EntrepriseRepository entrepriseRepository;
    @Mock ProjetRepository projetRepository;
    @InjectMocks EquipeServiceImpl service;

    private final Equipe equipe = Equipe.builder().id(1L).nom("A").build();

    @Test
    void assignToEntrepriseLinksBoth() {
        Entreprise entreprise = Entreprise.builder().id(2L).build();
        when(equipeRepository.findById(1L)).thenReturn(Optional.of(equipe));
        when(entrepriseRepository.findById(2L)).thenReturn(Optional.of(entreprise));
        when(equipeRepository.save(equipe)).thenReturn(equipe);
        assertThat(service.assignEquipeToEntreprise(1L, 2L).getEntreprise()).isSameAs(entreprise);
    }

    @Test
    void assignToProjetAddsTheProjet() {
        Projet projet = Projet.builder().id(3L).build();
        when(equipeRepository.findById(1L)).thenReturn(Optional.of(equipe));
        when(projetRepository.findById(3L)).thenReturn(Optional.of(projet));
        when(equipeRepository.save(equipe)).thenReturn(equipe);
        assertThat(service.assignEquipeToProjet(1L, 3L).getProjets()).containsExactly(projet);
    }

    @Test
    void assignUnknownEquipeFails() {
        when(equipeRepository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.assignEquipeToEntreprise(99L, 2L))
                .isInstanceOf(ResourceNotFoundException.class).hasMessageContaining("Equipe");
    }

    @Test
    void assignToUnknownEntrepriseFailsWithoutSaving() {
        when(equipeRepository.findById(1L)).thenReturn(Optional.of(equipe));
        when(entrepriseRepository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.assignEquipeToEntreprise(1L, 99L))
                .isInstanceOf(ResourceNotFoundException.class).hasMessageContaining("Entreprise");
        verify(equipeRepository, never()).save(any());
    }

    @Test
    void assignToUnknownProjetFailsWithoutSaving() {
        when(equipeRepository.findById(1L)).thenReturn(Optional.of(equipe));
        when(projetRepository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.assignEquipeToProjet(1L, 99L))
                .isInstanceOf(ResourceNotFoundException.class).hasMessageContaining("Projet");
        verify(equipeRepository, never()).save(any());
    }
}
