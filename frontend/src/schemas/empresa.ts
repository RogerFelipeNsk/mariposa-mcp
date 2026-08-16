import { z } from 'zod'
import { soDigitos } from '@/lib/format'
import { cepValido, cnpjValido, cpfValido, telefoneValido } from '@/lib/validadores'

/**
 * Schema Zod do formulario de empresa.
 *
 * Ele espelha as invariantes do agregado `Empresa` no backend: CNPJ e CPF
 * validos, endereco completo, CNAE principal obrigatorio e pelo menos um
 * representante. O backend revalida tudo -- este schema existe para a UX.
 */

const textoOpcional = z
  .string()
  .trim()
  .optional()
  .transform((v) => (v === '' ? undefined : v))

export const representanteSchema = z.object({
  nomeCompleto: z
    .string()
    .trim()
    .min(5, 'Informe o nome completo')
    .refine((v) => v.includes(' '), 'Informe nome e sobrenome'),
  cpf: z.string().trim().refine(cpfValido, 'CPF invalido'),
  telefone: z.string().trim().refine(telefoneValido, 'Telefone deve ter DDD + 8 ou 9 digitos'),
  email: z.union([z.string().email('E-mail invalido'), z.literal('')]).optional(),
  cargo: textoOpcional,
  principal: z.boolean(),
})

export const enderecoSchema = z.object({
  tipoLogradouro: textoOpcional,
  logradouro: z.string().trim().min(2, 'Logradouro e obrigatorio'),
  numero: textoOpcional,
  complemento: textoOpcional,
  bairro: z.string().trim().min(2, 'Bairro e obrigatorio'),
  cep: z.string().trim().refine(cepValido, 'CEP deve ter 8 digitos'),
  municipio: z.string().trim().min(2, 'Municipio e obrigatorio'),
  uf: z.string().trim().length(2, 'UF deve ter 2 letras'),
  codigoMunicipio: textoOpcional,
})

export const empresaSchema = z.object({
  cnpj: z.string().trim().refine(cnpjValido, 'CNPJ invalido'),
  razaoSocial: z.string().trim().min(3, 'Razao social e obrigatoria'),
  nomeFantasia: textoOpcional,
  situacaoCadastral: z.enum(['ATIVA', 'BAIXADA', 'SUSPENSA', 'INAPTA', 'NULA', 'NAO_INFORMADA']),
  naturezaJuridica: textoOpcional,
  porte: z.enum(['MEI', 'ME', 'EPP', 'DEMAIS', 'NAO_INFORMADO']),
  // String no formulario, numero no payload: um <input type="number"> devolve
  // string e coercao no schema faria o tipo de entrada divergir do de saida,
  // brigando com o zodResolver. A conversao acontece em paraPayload().
  capitalSocial: z
    .string()
    .trim()
    .refine((v) => v === '' || (!Number.isNaN(Number(v)) && Number(v) >= 0), 'Capital social invalido'),
  dataInicioAtividade: textoOpcional,
  email: z.union([z.string().email('E-mail invalido'), z.literal('')]).optional(),
  endereco: enderecoSchema,
  cnaePrincipal: z.string().trim().min(1, 'Selecione o CNAE principal'),
  cnaesSecundarios: z.array(z.string()),
  representantes: z
    .array(representanteSchema)
    .min(1, 'Informe pelo menos um representante legal')
    .refine(
      (reps) => reps.filter((r) => r.principal).length <= 1,
      'Apenas um representante pode ser o principal',
    )
    .refine(
      (reps) => new Set(reps.map((r) => soDigitos(r.cpf))).size === reps.length,
      'Ha representantes com o mesmo CPF',
    ),
  observacoes: textoOpcional,
})

export type EmpresaFormValues = z.infer<typeof empresaSchema>
export type RepresentanteFormValues = z.infer<typeof representanteSchema>

/** Estado inicial do formulario de cadastro. */
export const empresaVazia: EmpresaFormValues = {
  cnpj: '',
  razaoSocial: '',
  nomeFantasia: undefined,
  situacaoCadastral: 'ATIVA',
  naturezaJuridica: undefined,
  porte: 'NAO_INFORMADO',
  capitalSocial: '0',
  dataInicioAtividade: undefined,
  email: '',
  endereco: {
    tipoLogradouro: undefined,
    logradouro: '',
    numero: undefined,
    complemento: undefined,
    bairro: '',
    cep: '',
    municipio: '',
    uf: '',
    codigoMunicipio: undefined,
  },
  cnaePrincipal: '',
  cnaesSecundarios: [],
  representantes: [
    { nomeCompleto: '', cpf: '', telefone: '', email: '', cargo: undefined, principal: true },
  ],
  observacoes: undefined,
}
