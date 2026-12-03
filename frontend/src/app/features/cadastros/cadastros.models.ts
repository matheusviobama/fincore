interface Cadastro {
  id: number;
  nome: string;
  ativo: boolean;
  criadoEm: string;
  atualizadoEm: string;
}

export const contextos = { PF: 'Pessoa física (PF)', PJ: 'Pessoa jurídica (PJ)' };
export const tiposConta = {
  CONTA_CORRENTE: 'Conta corrente',
  POUPANCA: 'Poupança',
  CONTA_PAGAMENTO: 'Conta de pagamento',
  INVESTIMENTO: 'Investimento',
  CARTEIRA: 'Carteira',
  OUTROS: 'Outros',
};
export const tiposCategoria = { RECEITA: 'Receita', DESPESA: 'Despesa' };

export interface ContaEdicao {
  nome: string;
  tipo: keyof typeof tiposConta;
}

export interface ContaInclusao extends ContaEdicao {
  contexto: keyof typeof contextos;
  saldoInicial: string;
  dataSaldoInicial: string;
}

export interface Conta extends Cadastro, ContaInclusao {}

export interface CategoriaEdicao {
  nome: string;
}

export interface CategoriaInclusao extends CategoriaEdicao {
  tipo: keyof typeof tiposCategoria;
}

export interface Categoria extends Cadastro, CategoriaInclusao {}
