/**
 * Tipos do contrato da API (docs/API.md). Os nomes dos campos seguem exatamente o backend.
 */

// ---------- Envelope ----------

/** Uma requisição HTTP ao OpenBao, um comando SQL ao Postgres ou uma leitura de arquivo. */
export interface Chamada {
  alvo: 'OPENBAO' | 'POSTGRES' | 'ARQUIVO';
  /** Equivalente na CLI (bao ...), o SQL executado ou o comando shell. */
  cli: string;
  /** GET POST PUT DELETE LIST | SQL | LEITURA */
  metodo: string;
  /** URL no OpenBao (/v1/...), banco ou arquivo. */
  caminho: string;
  status: number | null;
  duracaoMs: number;
  identidade: string;
  cabecalhos: string[];
  corpo: string | null;
  resposta: string | null;
  erro: string | null;
}

/** Envelope didático: o payload + as chamadas feitas ao OpenBao/Postgres + o tempo total. */
export interface Resultado<T> {
  dados: T;
  chamadas: Chamada[];
  duracaoMs: number;
}

export interface ErroApi {
  status: number;
  mensagem: string;
  chamadas?: Chamada[];
}

export interface Remocao {
  nome: string;
  removido: boolean;
}

// ---------- Sistema ----------
export type EstadoSaude = 'ATIVO' | 'SELADO' | 'NAO_INICIALIZADO' | 'INDISPONIVEL';

export interface Saude {
  estado: EstadoSaude;
  versao: string | null;
  latenciaMs: number;
}

export interface Montagem {
  caminho: string;
  tipo: string;
  descricao: string;
  versao: string | null;
  accessor: string;
}

export interface DispositivoAuditoria {
  caminho: string;
  tipo: string;
  descricao: string;
  arquivo: string;
}

export interface Status {
  inicializado: boolean;
  selado: boolean;
  tipoSelo: string;
  limite: number;
  totalChaves: number;
  progresso: number;
  versao: string;
  armazenamento: string;
  nomeCluster: string | null;
  montagens: Montagem[];
  autenticacoes: Montagem[];
  auditorias: DispositivoAuditoria[];
}

export type SituacaoPasso = 'CRIADO' | 'JA_EXISTIA' | 'ATUALIZADO';

export interface PassoPreparacao {
  descricao: string;
  situacao: SituacaoPasso;
}

export interface Preparacao {
  passos: PassoPreparacao[];
}

export interface Credenciais {
  tokenRaiz: string;
  enderecoApi: string;
  comandos: string[];
}

// ---------- Selo ----------
export interface ChaveSelo {
  indice: number;
  chave: string;
}

export interface Selo {
  inicializado: boolean;
  selado: boolean;
  limite: number;
  totalChaves: number;
  progresso: number;
  nonce: string;
  chaves: ChaveSelo[];
}

// ---------- KV v2 ----------
export interface SegredoResumo {
  caminho: string;
  versaoAtual: number;
  totalVersoes: number;
  atualizadoEm: string;
  excluido: boolean;
  destruido: boolean;
}

export interface Segredo {
  caminho: string;
  versao: number;
  dados: Record<string, string> | null;
  criadoEm: string;
  excluidoEm: string | null;
  destruido: boolean;
}

export type EstadoVersao = 'ATIVA' | 'EXCLUIDA' | 'DESTRUIDA';

export interface VersaoKv {
  versao: number;
  criadoEm: string;
  excluidoEm: string | null;
  destruido: boolean;
  estado: EstadoVersao;
}

export interface Metadados {
  caminho: string;
  versaoAtual: number;
  versaoMaisAntiga: number;
  maxVersoes: number;
  casObrigatorio: boolean;
  criadoEm: string;
  atualizadoEm: string;
  versoes: VersaoKv[];
}

// ---------- Transit ----------
export type TipoChaveTransit =
  | 'aes256-gcm96'
  | 'chacha20-poly1305'
  | 'ed25519'
  | 'ecdsa-p256'
  | 'rsa-2048';

export interface VersaoChave {
  versao: number;
  criadaEm: string;
}

export interface ChaveTransit {
  nome: string;
  tipo: string;
  versaoAtual: number;
  versaoMinimaDecriptacao: number;
  versaoMinimaCriptografia: number;
  versoes: VersaoChave[];
  suportaCriptografia: boolean;
  suportaAssinatura: boolean;
  exclusaoPermitida: boolean;
}

export interface Cifrado {
  textoCifrado: string;
  versaoChave: number;
  textoPlanoBase64: string | null;
}

export interface Decifrado {
  textoPlano: string;
  textoPlanoBase64: string;
}

export interface Assinatura {
  assinatura: string;
  versaoChave: number;
}

export interface Verificacao {
  valida: boolean;
}

// ---------- Database ----------
export interface ConexaoBanco {
  nome: string;
  plugin: string;
  urlConexao: string;
  usuario: string;
  papeisPermitidos: string[];
}

export interface PapelBanco {
  nome: string;
  ttlPadraoSegundos: number;
  ttlMaximoSegundos: number;
  sqlCriacao: string[];
}

export interface ConfiguracaoBanco {
  conexao: ConexaoBanco;
  papeis: PapelBanco[];
}

export interface CredencialBanco {
  papel: string;
  usuario: string;
  senha: string;
  leaseId: string;
  duracaoSegundos: number;
  renovavel: boolean;
  emitidaEm: string;
}

export interface Lease {
  leaseId: string;
  papel: string;
  emitidoEm: string;
  expiraEm: string;
  ttlSegundos: number;
  renovavel: boolean;
  ultimaRenovacao: string | null;
}

export interface Produto {
  id: number;
  nome: string;
  preco: number;
}

export interface TesteConexao {
  conectou: boolean;
  usuarioAtual: string | null;
  produtos: Produto[];
  escritaPermitida: boolean | null;
  mensagem: string;
}

export interface UsuarioBanco {
  nome: string;
  validoAte: string | null;
}

// ---------- PKI ----------
export interface AutoridadeCertificadora {
  nomeComum: string;
  serial: string;
  validoDe: string;
  validoAte: string;
  emissor: string;
  certificadoPem: string;
}

export interface PapelPki {
  nome: string;
  dominiosPermitidos: string[];
  permiteSubdominios: boolean;
  ttlMaximoSegundos: number;
  tipoChave: string;
  bitsChave: number;
}

export interface Certificado {
  serial: string;
  nomeComum: string;
  nomesAlternativos: string[];
  emissor: string;
  validoDe: string;
  validoAte: string;
  certificadoPem: string;
  chavePrivadaPem: string;
  tipoChavePrivada: string;
}

export interface CertificadoResumo {
  serial: string;
  nomeComum: string;
  emissor: string;
  validoDe: string;
  validoAte: string;
  revogado: boolean;
  autoridade: boolean;
}

export interface Revogacao {
  serial: string;
  revogadoEm: string;
}

// ---------- Políticas e tokens ----------
export interface Politica {
  nome: string;
  hcl: string;
  embutida: boolean;
}

export interface TokenResumo {
  accessor: string;
  nomeExibicao: string;
  politicas: string[];
  ttlSegundos: number;
  expiraEm: string | null;
  caminhoCriacao: string;
  orfao: boolean;
  usosRestantes: number;
}

export interface TokenCriado {
  token: string;
  accessor: string;
  politicas: string[];
  ttlSegundos: number;
  renovavel: boolean;
}

export type OperacaoTeste = 'LER' | 'ESCREVER' | 'LISTAR' | 'EXCLUIR';

export interface TesteAcesso {
  permitido: boolean;
  status: number;
  capacidades: string[];
  mensagem: string;
  resposta: unknown;
}

// ---------- AppRole ----------
export interface PapelAppRole {
  nome: string;
  roleId: string;
  politicas: string[];
  ttlTokenSegundos: number;
  ttlMaximoTokenSegundos: number;
  ttlSecretIdSegundos: number;
  usosSecretId: number;
}

export interface Embrulho {
  token: string;
  ttlSegundos: number;
  criadoEm: string;
  caminhoCriacao: string;
}

export interface SecretIdGerado {
  secretId: string | null;
  accessor: string | null;
  ttlSegundos: number | null;
  usos: number | null;
  embrulho: Embrulho | null;
}

export interface Login {
  token: string;
  accessor: string;
  politicas: string[];
  ttlSegundos: number;
  renovavel: boolean;
  metadados: Record<string, string> | null;
}

// ---------- Auditoria ----------
export interface EventoAuditoria {
  hora: string;
  tipo: string;
  operacao: string;
  caminho: string;
  identidade: string;
  politicas: string[];
  enderecoRemoto: string;
  erro: string | null;
  tokenHmac: string | null;
  json: string;
}

export interface HashAuditoria {
  valor: string;
  hmac: string;
  ocorrencias: number;
}

// ---------- Console ----------
export type MetodoConsole = 'GET' | 'POST' | 'PUT' | 'DELETE' | 'LIST';

export interface Console {
  status: number;
  resposta: unknown;
  erro: string | null;
}
