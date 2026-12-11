export function useAvisoBiblioteca() {
  return useState<{ caminho: string, mensagem: string } | null>('aviso-biblioteca', () => null)
}
