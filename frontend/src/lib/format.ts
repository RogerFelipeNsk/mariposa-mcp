/** Mascaras e formatadores de exibicao. Nenhuma regra de negocio aqui -- so apresentacao. */

export const soDigitos = (valor: string) => valor.replace(/\D/g, '')

export function mascaraCnpj(valor: string): string {
  const d = soDigitos(valor).slice(0, 14)
  return d
    .replace(/^(\d{2})(\d)/, '$1.$2')
    .replace(/^(\d{2})\.(\d{3})(\d)/, '$1.$2.$3')
    .replace(/\.(\d{3})(\d)/, '.$1/$2')
    .replace(/(\d{4})(\d)/, '$1-$2')
}

export function mascaraCpf(valor: string): string {
  const d = soDigitos(valor).slice(0, 11)
  return d
    .replace(/^(\d{3})(\d)/, '$1.$2')
    .replace(/^(\d{3})\.(\d{3})(\d)/, '$1.$2.$3')
    .replace(/\.(\d{3})(\d)/, '.$1-$2')
}

export function mascaraTelefone(valor: string): string {
  const d = soDigitos(valor).slice(0, 11)
  if (d.length <= 10) {
    return d.replace(/^(\d{2})(\d)/, '($1) $2').replace(/(\d{4})(\d)/, '$1-$2')
  }
  return d.replace(/^(\d{2})(\d)/, '($1) $2').replace(/(\d{5})(\d)/, '$1-$2')
}

export function mascaraCep(valor: string): string {
  return soDigitos(valor).slice(0, 8).replace(/^(\d{5})(\d)/, '$1-$2')
}

const moeda = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' })

export const formatarMoeda = (valor: number | null | undefined) => moeda.format(valor ?? 0)

const dataHora = new Intl.DateTimeFormat('pt-BR', { dateStyle: 'short' })

export function formatarData(iso: string | null | undefined): string {
  if (!iso) return '—'
  const data = new Date(iso)
  return Number.isNaN(data.getTime()) ? '—' : dataHora.format(data)
}

const numero = new Intl.NumberFormat('pt-BR')

export const formatarNumero = (valor: number) => numero.format(valor)

/** Rotulos legiveis dos enums do backend. */
export const rotuloSituacao: Record<string, string> = {
  ATIVA: 'Ativa na Receita',
  BAIXADA: 'Baixada',
  SUSPENSA: 'Suspensa',
  INAPTA: 'Inapta',
  NULA: 'Nula',
  NAO_INFORMADA: 'Nao informada',
}

export const rotuloPorte: Record<string, string> = {
  MEI: 'MEI',
  ME: 'Microempresa (ME)',
  EPP: 'Pequeno Porte (EPP)',
  DEMAIS: 'Demais',
  NAO_INFORMADO: 'Nao informado',
}

export const UFS = [
  'AC', 'AL', 'AP', 'AM', 'BA', 'CE', 'DF', 'ES', 'GO', 'MA', 'MT', 'MS', 'MG',
  'PA', 'PB', 'PR', 'PE', 'PI', 'RJ', 'RN', 'RS', 'RO', 'RR', 'SC', 'SP', 'SE', 'TO',
] as const
