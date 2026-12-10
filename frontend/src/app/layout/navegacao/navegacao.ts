import { Component, output } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { GRUPOS, GrupoModulo, MODULOS, ModuloLab } from '../../core/modulos';
import { TipoTag } from '../../shared/ui/tipo-tag/tipo-tag';
import { StatusServidor } from '../status-servidor';

interface GrupoNav {
  nome: GrupoModulo;
  modulos: ModuloLab[];
}

/** Barra lateral desenhada como a árvore de montagens do OpenBao: cada página é o caminho que usa. */
@Component({
  selector: 'app-navegacao',
  imports: [RouterLink, RouterLinkActive, TipoTag, StatusServidor],
  templateUrl: './navegacao.html',
  styleUrl: './navegacao.scss',
})
export class Navegacao {
  /** Emitido ao escolher um link (fecha o menu no celular). */
  readonly navegou = output<void>();

  protected readonly grupos: GrupoNav[] = GRUPOS.map((nome) => ({
    nome,
    modulos: MODULOS.filter((m) => m.grupo === nome),
  }));
}
