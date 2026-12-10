import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { App } from './app';

describe('App', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
  });

  it('deve renderizar a navegação com os módulos e o terminal', async () => {
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    const elemento = fixture.nativeElement as HTMLElement;
    const navegacao = elemento.querySelector('app-navegacao');
    expect(navegacao).toBeTruthy();
    expect(navegacao?.textContent).toContain('Selo e deslacre');
    expect(navegacao?.textContent).toContain('secret/');
    expect(elemento.querySelector('app-terminal-dock')?.textContent).toContain('Terminal');
  });
});
