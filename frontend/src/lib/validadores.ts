import { soDigitos } from '@/lib/format'

/**
 * Validacao de CNPJ/CPF no cliente.
 *
 * Isto NAO substitui a validacao do dominio no backend -- ela continua sendo a
 * fonte da verdade. Aqui o objetivo e outro: dar feedback instantaneo enquanto
 * o usuario digita, sem ida e volta ao servidor.
 */

export function cnpjValido(valor: string): boolean {
  const d = soDigitos(valor)
  if (d.length !== 14 || /^(\d)\1+$/.test(d)) return false

  const digito = (base: string, pesos: number[]) => {
    const soma = pesos.reduce((acc, peso, i) => acc + Number(base[i]) * peso, 0)
    const resto = soma % 11
    return resto < 2 ? 0 : 11 - resto
  }

  const primeiro = digito(d, [5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2])
  const segundo = digito(d, [6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2])
  return primeiro === Number(d[12]) && segundo === Number(d[13])
}

export function cpfValido(valor: string): boolean {
  const d = soDigitos(valor)
  if (d.length !== 11 || /^(\d)\1+$/.test(d)) return false

  const digito = (quantidade: number, pesoInicial: number) => {
    let soma = 0
    for (let i = 0; i < quantidade; i++) soma += Number(d[i]) * (pesoInicial - i)
    const resto = (soma * 10) % 11
    return resto === 10 ? 0 : resto
  }

  return digito(9, 10) === Number(d[9]) && digito(10, 11) === Number(d[10])
}

export const telefoneValido = (valor: string) => {
  const d = soDigitos(valor)
  return d.length === 10 || d.length === 11
}

export const cepValido = (valor: string) => soDigitos(valor).length === 8
