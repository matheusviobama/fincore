import { HttpErrorResponse } from '@angular/common/http';

interface ProblemDetail {
  codigo?: string;
  detail?: string;
  erros?: Record<string, string>;
}

export function problemaCadastro(erro: unknown): { mensagem: string; campos: Record<string, string> } {
  if (erro instanceof HttpErrorResponse) {
    const problema: ProblemDetail | null = erro.error;
    if (erro.status === 400) {
      return {
        mensagem: problema?.detail || 'Verifique os campos informados.',
        campos: problema?.erros ?? {},
      };
    }
    if (erro.status === 404 || problema?.codigo === 'CADASTRO_NAO_ENCONTRADO') {
      return { mensagem: problema?.detail || 'O cadastro não foi encontrado.', campos: {} };
    }
    if (erro.status === 409 || problema?.codigo === 'CADASTRO_DUPLICADO' || problema?.codigo === 'REGISTRO_DUPLICADO') {
      return { mensagem: problema?.detail || 'Já existe um cadastro com os dados informados.', campos: {} };
    }
  }
  return { mensagem: 'Não foi possível concluir a operação. Tente novamente.', campos: {} };
}

export function formatarBrl(decimal: string): string {
  const [inteiro, fracao = ''] = decimal.replace(/^-/, '').split('.');
  const agrupado = inteiro.replace(/\B(?=(\d{3})+(?!\d))/g, '.');
  return `${decimal.startsWith('-') ? '-' : ''}R$\u00a0${agrupado},${fracao.padEnd(2, '0')}`;
}
