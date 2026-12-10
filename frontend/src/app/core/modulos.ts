/** Tipo visual de um módulo — corresponde à área do OpenBao que ele explora. */
export type TipoModulo =
  | 'sys'
  | 'kv'
  | 'transit'
  | 'database'
  | 'pki'
  | 'acl'
  | 'approle'
  | 'audit'
  | 'api';

export type GrupoModulo =
  | 'Fundamentos'
  | 'Motores de segredos'
  | 'Identidade e acesso'
  | 'Ferramentas';

export interface ModuloLab {
  /** Rota do Angular ('' = início). */
  rota: string;
  titulo: string;
  tipo: TipoModulo;
  /** Caminho de montagem que o módulo usa no OpenBao — a navegação é desenhada como uma árvore de mounts. */
  caminho: string;
  /** O que o aluno aprende ali, em uma frase. */
  aprende: string;
  grupo: GrupoModulo;
}

export const ROTULO_TIPO: Record<TipoModulo, string> = {
  sys: 'SYS',
  kv: 'KV v2',
  transit: 'TRANSIT',
  database: 'DATABASE',
  pki: 'PKI',
  acl: 'ACL',
  approle: 'APPROLE',
  audit: 'AUDIT',
  api: 'API',
};

export const GRUPOS: readonly GrupoModulo[] = [
  'Fundamentos',
  'Motores de segredos',
  'Identidade e acesso',
  'Ferramentas',
];

export const MODULOS: readonly ModuloLab[] = [
  {
    rota: '',
    titulo: 'Início e visão geral',
    tipo: 'sys',
    caminho: 'sys/',
    aprende: 'Estado do servidor, engines montadas, métodos de autenticação e auditoria.',
    grupo: 'Fundamentos',
  },
  {
    rota: 'selo',
    titulo: 'Selo e deslacre',
    tipo: 'sys',
    caminho: 'sys/seal',
    aprende: 'A chave raiz dividida em 5 partes (Shamir): 3 guardiões abrem o cofre.',
    grupo: 'Fundamentos',
  },
  {
    rota: 'kv',
    titulo: 'Segredos versionados',
    tipo: 'kv',
    caminho: 'secret/',
    aprende: 'KV v2: versões, exclusão reversível, destruição definitiva e check-and-set.',
    grupo: 'Motores de segredos',
  },
  {
    rota: 'transit',
    titulo: 'Criptografia como serviço',
    tipo: 'transit',
    caminho: 'transit/',
    aprende: 'Cifrar sem guardar o dado: rotação de chave, rewrap e assinatura digital.',
    grupo: 'Motores de segredos',
  },
  {
    rota: 'database',
    titulo: 'Credenciais dinâmicas',
    tipo: 'database',
    caminho: 'database/',
    aprende: 'Um usuário do Postgres novo a cada pedido, com prazo de validade (lease).',
    grupo: 'Motores de segredos',
  },
  {
    rota: 'pki',
    titulo: 'Certificados',
    tipo: 'pki',
    caminho: 'pki/',
    aprende: 'Uma autoridade certificadora interna emitindo certificados de vida curta.',
    grupo: 'Motores de segredos',
  },
  {
    rota: 'politicas',
    titulo: 'Políticas e tokens',
    tipo: 'acl',
    caminho: 'sys/policies/acl',
    aprende: 'Tudo é negado por padrão: políticas HCL liberam caminhos e capacidades.',
    grupo: 'Identidade e acesso',
  },
  {
    rota: 'approle',
    titulo: 'AppRole e wrapping',
    tipo: 'approle',
    caminho: 'auth/approle',
    aprende: 'Login de máquinas com role_id + secret_id entregue num envelope de uso único.',
    grupo: 'Identidade e acesso',
  },
  {
    rota: 'auditoria',
    titulo: 'Auditoria',
    tipo: 'audit',
    caminho: 'audit: arquivo/',
    aprende: 'Cada requisição registrada em JSON, com valores sensíveis trocados por HMAC.',
    grupo: 'Ferramentas',
  },
  {
    rota: 'console',
    titulo: 'Console da API',
    tipo: 'api',
    caminho: '/v1/*',
    aprende: 'Qualquer endpoint do OpenBao direto pela API HTTP — a CLI é só um cliente.',
    grupo: 'Ferramentas',
  },
];
