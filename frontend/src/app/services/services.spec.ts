import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { EntrepriseService } from './entreprise.service';
import { EquipeService } from './equipe.service';
import { ProjetDetailleService } from './projet-detaille.service';
import { ProjetService } from './projet.service';

describe('API services', () => {
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('should call the API through relative URLs', () => {
    TestBed.inject(EntrepriseService).getAll().subscribe();
    TestBed.inject(EquipeService).getAll().subscribe();
    TestBed.inject(ProjetService).getAll().subscribe();
    TestBed.inject(ProjetDetailleService).getAll().subscribe();
    for (const path of ['entreprise', 'equipe', 'projet', 'projet-detaille']) {
      http.expectOne(`/api/${path}/all`).flush([]);
    }
  });

  it('should send the new entreprise to the backend', () => {
    const entreprise = { nom: 'ESPRIT', adresse: 'Ariana' };
    TestBed.inject(EntrepriseService).add(entreprise).subscribe();
    const request = http.expectOne('/api/entreprise/add');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual(entreprise);
    request.flush({ id: 1, ...entreprise });
  });
});
