export const moedaPositiva = /^(?=.*[1-9])[0-9]{1,17}(?:[,.][0-9]{1,2})?$/;

export function dataLocal(data = new Date()): string {
  return [data.getFullYear(), data.getMonth() + 1, data.getDate()]
    .map(parte => String(parte).padStart(2, '0')).join('-');
}

export function exibirData(data: string): string {
  return data.split('-').reverse().join('/');
}
