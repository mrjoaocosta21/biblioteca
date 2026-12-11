import { DatabaseSync } from 'node:sqlite'
import type { TransacaoEscrita } from '../aplicacao/repositorios.ts'
import { prepararEsquema } from './esquema-sqlite.ts'

export function abrirBanco(arquivo: string) {
  const conexao = new DatabaseSync(arquivo, { enableForeignKeyConstraints: true })
  const transacao: TransacaoEscrita = {
    executar<T>(operacao: () => T): T {
      // Reserva a escrita antes das leituras que determinam se a operação pode prosseguir.
      conexao.exec('BEGIN IMMEDIATE')
      try {
        const resultado = operacao()
        conexao.exec('COMMIT')
        return resultado
      } catch (erro) {
        try {
          conexao.exec('ROLLBACK')
        } catch (falhaRollback) {
          conexao.close()
          throw new AggregateError([erro, falhaRollback], 'Falha ao reverter a transação SQLite.')
        }
        throw erro
      }
    },
  }

  try {
    conexao.exec('PRAGMA busy_timeout = 5000')
    transacao.executar(() => prepararEsquema(conexao))
    return { conexao, transacao }
  } catch (erro) {
    if (conexao.isOpen) conexao.close()
    throw erro
  }
}
