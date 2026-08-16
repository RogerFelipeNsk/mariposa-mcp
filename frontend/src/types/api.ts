/**
 * Tipos que espelham os DTOs do backend (`adapter.in.rest.dto`).
 *
 * Manter esse espelho a mao e uma escolha consciente para um projeto deste
 * tamanho: sem gerador de codigo, sem etapa extra de build. Se a API crescer
 * muito, o caminho natural e gerar isto a partir do `/v3/api-docs`.
 */

export type StatusEmpresa = 'ATIVA' | 'INATIVA'

export type SituacaoCadastral =
  | 'ATIVA'
  | 'BAIXADA'
  | 'SUSPENSA'
  | 'INAPTA'
  | 'NULA'
  | 'NAO_INFORMADA'

export type PorteEmpresa = 'MEI' | 'ME' | 'EPP' | 'DEMAIS' | 'NAO_INFORMADO'

export interface Endereco {
  tipoLogradouro?: string | null
  logradouro: string
  numero?: string | null
  complemento?: string | null
  bairro: string
  cep: string
  cepFormatado?: string
  municipio: string
  uf: string
  codigoMunicipio?: string | null
  linhaUnica?: string
}

export interface Atividade {
  codigo: string
  codigoFormatado: string
  descricao: string
  principal: boolean
}

export interface Representante {
  nomeCompleto: string
  cpf: string
  cpfFormatado?: string
  telefone: string
  telefoneFormatado?: string
  email?: string | null
  cargo?: string | null
  principal: boolean
}

export interface Empresa {
  id: string
  cnpj: string
  cnpjFormatado: string
  razaoSocial: string
  nomeFantasia?: string | null
  situacaoCadastral: SituacaoCadastral
  dataSituacaoCadastral?: string | null
  naturezaJuridica?: string | null
  porte: PorteEmpresa
  porteDescricao: string
  capitalSocial: number
  dataInicioAtividade?: string | null
  anosDeAtividade?: number | null
  email?: string | null
  status: StatusEmpresa
  endereco: Endereco
  atividades: Atividade[]
  representantes: Representante[]
  observacoes?: string | null
  criadoEm: string
  atualizadoEm: string
}

export interface EmpresaResumo {
  id: string
  cnpj: string
  cnpjFormatado: string
  razaoSocial: string
  nomeFantasia?: string | null
  status: StatusEmpresa
  situacaoCadastral: SituacaoCadastral
  municipio: string
  uf: string
  cnaePrincipal?: string | null
  cnaePrincipalDescricao?: string | null
  representantePrincipal: string
  quantidadeRepresentantes: number
  criadoEm: string
}

export interface Pagina<T> {
  conteudo: T[]
  pagina: number
  tamanho: number
  totalElementos: number
  totalPaginas: number
  primeira: boolean
  ultima: boolean
}

export interface Contagem {
  chave: string
  rotulo: string
  quantidade: number
}

export interface ResumoEmpresas {
  total: number
  ativas: number
  inativas: number
  ativasNaReceita: number
  cadastradasUltimos30Dias: number
  totalRepresentantes: number
  capitalSocialTotal: number
  percentualAtivas: number
  topUfs: Contagem[]
  topCnaes: Contagem[]
}

export interface Cnae {
  codigo: string
  codigoFormatado: string
  descricao: string
  rotulo: string
}

export interface SocioReceita {
  nome: string
  cpfMascarado: string
  qualificacao: string
  entradaSociedade?: string | null
  faixaEtaria?: string | null
}

/** Corpo aceito por POST /empresas -- tambem e o formato da "sugestao" da consulta de CNPJ. */
export interface EmpresaPayload {
  cnpj: string
  razaoSocial: string
  nomeFantasia?: string | null
  situacaoCadastral?: string | null
  dataSituacaoCadastral?: string | null
  naturezaJuridica?: string | null
  porte?: string | null
  capitalSocial?: number | null
  dataInicioAtividade?: string | null
  email?: string | null
  endereco: Omit<Endereco, 'cepFormatado' | 'linhaUnica'>
  cnaePrincipal: string
  cnaesSecundarios: string[]
  representantes: Array<Omit<Representante, 'cpfFormatado' | 'telefoneFormatado'>>
  observacoes?: string | null
}

export interface RascunhoCadastro {
  jaCadastrada: boolean
  pendencias: string[]
  sugestao: EmpresaPayload
  quadroSocietario: SocioReceita[]
  telefones: string[]
}

/** Envelope de erro padrao da API. */
export interface ErroApi {
  codigo: string
  mensagem: string
  status: number
  caminho?: string
  momento?: string
  campos?: Array<{ campo: string; mensagem: string }>
}
