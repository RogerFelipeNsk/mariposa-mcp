Essa aqui é a api para buscar dados de cnpj, a api é publica e tem um rate limit e podemos utilizar , como é só pra testes, atende muito bem, a chamada é feita para o endereço abaixo passando o cnpj ali na url
https://api.opencnpj.org/53291228000144?datasets=receita

o Retorno quando o cnpj existe é assim:
{
  "cnpj": "53291228000144",
  "razao_social": "SOLICITI - SOLUCOES INTELIGENTE EM LICITACOES LTDA",
  "nome_fantasia": "SOLICITI",
  "situacao_cadastral": "Ativa",
  "data_situacao_cadastral": "2023-12-22",
  "matriz_filial": "Matriz",
  "data_inicio_atividade": "2023-12-22",
  "cnae_principal": "6202300",
  "cnaes_secundarios": [
    "6203100",
    "8599604",
    "7020400",
    "6204000",
    "8211300"
  ],
  "cnaes": [
    {
      "codigo": "6202300",
      "descricao": "Desenvolvimento e licenciamento de programas de computador customizáveis",
      "is_principal": true
    },
    {
      "codigo": "6203100",
      "descricao": "Desenvolvimento e licenciamento de programas de computador não-customizáveis",
      "is_principal": false
    },
    {
      "codigo": "8599604",
      "descricao": "Treinamento em desenvolvimento profissional e gerencial",
      "is_principal": false
    },
    {
      "codigo": "7020400",
      "descricao": "Atividades de consultoria em gestão empresarial, exceto consultoria técnica específica",
      "is_principal": false
    },
    {
      "codigo": "6204000",
      "descricao": "Consultoria em tecnologia da informação",
      "is_principal": false
    },
    {
      "codigo": "8211300",
      "descricao": "Serviços combinados de escritório e apoio administrativo",
      "is_principal": false
    }
  ],
  "natureza_juridica": "Sociedade Empresária Limitada",
  "tipo_logradouro": "AVENIDA",
  "logradouro": "MINAS GERAIS  ATE 698/699",
  "numero": "649",
  "complemento": "",
  "bairro": "ESTADOS",
  "cep": "89086823",
  "uf": "SC",
  "municipio": "INDAIAL",
  "codigo_municipio": "8147",
  "email": "PROCESSO@ROYALADVICE.COM.BR",
  "telefones": [
    {
      "ddd": "68",
      "numero": "32264050",
      "is_fax": false
    },
    {
      "ddd": "0000",
      "numero": "00000000",
      "is_fax": false
    }
  ],
  "capital_social": "20000,00",
  "qualificacao_responsavel": {
    "codigo": "49",
    "descricao": "Sócio-Administrador"
  },
  "ente_federativo": "",
  "porte_empresa": "Microempresa (ME)",
  "opcao_simples": "S",
  "data_opcao_simples": "2023-12-22",
  "data_exclusao_simples": "0000-00-00",
  "opcao_mei": "N",
  "data_opcao_mei": "0000-00-00",
  "data_exclusao_mei": "0000-00-00",
  "motivo_situacao_cadastral": {
    "codigo": "00",
    "descricao": "SEM MOTIVO"
  },
  "nome_cidade_exterior": "",
  "codigo_pais": "105",
  "pais": {
    "codigo": "105",
    "descricao": "BRASIL"
  },
  "situacao_especial": "",
  "data_situacao_especial": "",
  "QSA": [
    {
      "nome_socio": "PABLO DE SOUSA BARROS ESCURRA",
      "cnpj_cpf_socio": "***763352**",
      "qualificacao_socio": "Sócio-Administrador",
      "data_entrada_sociedade": "2023-12-22",
      "identificador_socio": "Pessoa Física",
      "codigo_pais": "",
      "pais": {
        "codigo": "",
        "descricao": ""
      },
      "representante_legal": "***000000**",
      "nome_representante": "",
      "qualificacao_representante": {
        "codigo": "00",
        "descricao": "Não informada"
      },
      "faixa_etaria": "31 a 40 anos"
    },
    {
      "nome_socio": "ROGER FELIPE PEREIRA",
      "cnpj_cpf_socio": "***413062**",
      "qualificacao_socio": "Sócio-Administrador",
      "data_entrada_sociedade": "2023-12-22",
      "identificador_socio": "Pessoa Física",
      "codigo_pais": "",
      "pais": {
        "codigo": "",
        "descricao": ""
      },
      "representante_legal": "***000000**",
      "nome_representante": "",
      "qualificacao_representante": {
        "codigo": "00",
        "descricao": "Não informada"
      },
      "faixa_etaria": "31 a 40 anos"
    }
  ]
}

