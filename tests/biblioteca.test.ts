import assert from 'node:assert/strict'
import { mkdtempSync, rmSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'
import { DatabaseSync } from 'node:sqlite'
import { test, type TestContext } from 'node:test'
import { Worker } from 'node:worker_threads'
import { criarBiblioteca } from '../server/biblioteca.ts'
import { ErroBiblioteca } from '../server/dominio/validacao.ts'

const dados = { titulo: 'A hora da estrela', autor: 'Clarice Lispector', categoria: 'Romance' }
const hoje = () => '2026-12-11'

function arquivoTemporario(teste: TestContext) {
  const pasta = mkdtempSync(join(tmpdir(), 'biblioteca-nuxt-'))
  teste.after(() => rmSync(pasta, { recursive: true, force: true }))
  return join(pasta, 'biblioteca.db')
}

function temErro(status: number, campo?: string) {
  return (erro: unknown) => erro instanceof ErroBiblioteca && erro.status === status && erro.campo === campo
}

test('valida cadastros, preserva a ordem e mantém o histórico depois da exclusão', teste => {
  const caminho = arquivoTemporario(teste)
  const { catalogo, circulacao, fechar } = criarBiblioteca(caminho, hoje)
  try {
    assert.throws(() => catalogo.cadastrar({ ...dados, id: '12abc' }), temErro(400, 'id'))
    assert.throws(() => catalogo.cadastrar({ ...dados, id: '12\n' }), temErro(400, 'id'))
    assert.throws(() => catalogo.cadastrar({ ...dados, id: 12, titulo: 'A\nB' }), temErro(400, 'titulo'))
    assert.throws(() => catalogo.cadastrar({ ...dados, id: 2_147_483_648 }), temErro(400, 'id'))

    catalogo.cadastrar({ ...dados, id: '012' })
    catalogo.cadastrar({ ...dados, id: '5', titulo: 'Outro livro' })
    assert.throws(() => catalogo.cadastrar({ ...dados, id: 12 }), temErro(409, 'id'))
    assert.equal(catalogo.buscar('012').id, '12')
    const leitor = circulacao.cadastrarLeitor({ id: 3, nome: '  Ana  ' })
    assert.deepEqual(leitor, { id: 3, nome: 'Ana' })
    assert.throws(() => circulacao.cadastrarLeitor({ id: 3, nome: 'Outra pessoa' }), temErro(409, 'id'))
    assert.throws(() => circulacao.emprestar('12', 4), temErro(404, 'leitorId'))
    assert.equal(catalogo.buscar('12').emprestado, false)

    circulacao.emprestar('012', 3)
    assert.throws(() => circulacao.emprestar('12', 3), temErro(409, 'livroId'))
    assert.throws(() => catalogo.excluir('12', dados.titulo), temErro(409))
    const editado = catalogo.editar('12', { ...dados, titulo: 'Título atualizado' })
    assert.equal(editado.emprestado, true)
    assert.deepEqual(catalogo.listar().map(livro => livro.id), ['12', '5'])
    circulacao.devolver('12')
    assert.throws(() => circulacao.devolver('12'), temErro(409, 'livroId'))
    assert.throws(() => catalogo.excluir('12', dados.titulo), temErro(409))
    catalogo.excluir('12', editado.titulo)
  } finally {
    fechar()
  }

  const reaberto = criarBiblioteca(caminho, hoje)
  try {
    assert.deepEqual(reaberto.catalogo.listar().map(livro => livro.id), ['5'])
    const historico = reaberto.circulacao.historicoPorLivro('12')
    assert.deepEqual(historico, reaberto.circulacao.historicoPorLeitor(3))
    assert.equal(historico.length, 1)
    assert.equal(historico[0]?.tituloLivro, dados.titulo)
    assert.equal(historico[0]?.devolucao, hoje())
  } finally {
    reaberto.fechar()
  }
})

test('migra IDs numéricos, preserva empréstimos e devolve livros da versão sem histórico', teste => {
  const caminho = arquivoTemporario(teste)
  const antigo = new DatabaseSync(caminho)
  antigo.exec(`
    CREATE TABLE livros (ordem INTEGER PRIMARY KEY, id INTEGER NOT NULL UNIQUE,
      titulo TEXT, autor TEXT, categoria TEXT, emprestado INTEGER);
    CREATE TABLE leitores (id INTEGER PRIMARY KEY, nome TEXT NOT NULL);
    CREATE TABLE emprestimos (id INTEGER PRIMARY KEY, livro_id INTEGER,
      livro_em_catalogo INTEGER REFERENCES livros(id) ON DELETE SET NULL,
      titulo_livro TEXT, leitor_id INTEGER REFERENCES leitores(id), retirado_em TEXT, devolvido_em TEXT);
    INSERT INTO livros VALUES (1, 70, 'Antigo', 'Autor', 'Categoria', 1);
    INSERT INTO livros VALUES (2, 50, 'Mais recente', 'Autor', 'Categoria', 0);
    INSERT INTO leitores VALUES (2, 'Leitor antigo');
    INSERT INTO emprestimos VALUES (1, 50, 50, 'Mais recente', 2, '2026-12-09', NULL);
    INSERT INTO emprestimos VALUES (2, 20, NULL, 'Já removido', 2, '2026-12-01', '2026-12-02');
  `)
  antigo.close()

  const { catalogo, circulacao, fechar } = criarBiblioteca(caminho, hoje)
  try {
    assert.deepEqual(catalogo.listar().map(livro => [livro.id, livro.emprestado]), [['70', true], ['50', true]])
    circulacao.devolver('70')
    assert.deepEqual(circulacao.historicoPorLivro('70'), [])
    circulacao.devolver('50')
    assert.equal(circulacao.historicoPorLivro('50')[0]?.devolucao, hoje())
    assert.equal(circulacao.historicoPorLeitor(2)[0]?.tituloLivro, 'Já removido')
    catalogo.excluir('50', 'Mais recente')
    assert.equal(circulacao.historicoPorLivro('50').length, 1)
  } finally {
    fechar()
  }
})

test('consulta IDs textuais legados sem confundir zeros à esquerda', teste => {
  const caminho = arquivoTemporario(teste)
  const biblioteca = criarBiblioteca(caminho, hoje)
  try {
    const conexao = new DatabaseSync(caminho)
    try {
      const inserir = conexao.prepare('INSERT INTO livros VALUES (NULL, ?, ?, ?, ?, 0)')
      inserir.run('BIB/01', dados.titulo, dados.autor, dados.categoria)
      inserir.run('007', 'Edição legada', dados.autor, dados.categoria)
    } finally {
      conexao.close()
    }
    const { catalogo, circulacao } = biblioteca
    catalogo.cadastrar({ ...dados, id: 7 })
    circulacao.cadastrarLeitor({ id: 2, nome: 'Leitor' })
    circulacao.emprestar('7', 2)
    assert.equal(catalogo.buscar('007').titulo, 'Edição legada')
    assert.deepEqual(circulacao.historicoPorLivro('007'), [])
    circulacao.emprestar('BIB/01', 2)
    circulacao.devolver('BIB/01')
    assert.equal(circulacao.historicoPorLivro('BIB/01')[0]?.devolucao, hoje())
  } finally {
    biblioteca.fechar()
  }
})

test('reverte falha real de escrita e permite uma nova tentativa', teste => {
  const caminho = arquivoTemporario(teste)
  const { catalogo, circulacao, fechar } = criarBiblioteca(caminho, hoje)
  teste.after(fechar)
  catalogo.cadastrar({ ...dados, id: 1 })
  circulacao.cadastrarLeitor({ id: 2, nome: 'Leitor' })
  const conexao = new DatabaseSync(caminho)
  try {
    conexao.exec(`
      CREATE TRIGGER falha_insercao BEFORE INSERT ON emprestimos
      BEGIN SELECT RAISE(ABORT, 'falha de gravação'); END;
    `)
    assert.throws(() => circulacao.emprestar(1, 2), /falha de gravação/)
    assert.equal(catalogo.buscar(1).emprestado, false)
    assert.deepEqual(circulacao.historicoPorLivro(1), [])
    conexao.exec('DROP TRIGGER falha_insercao')
    circulacao.emprestar(1, 2)
    assert.equal(catalogo.buscar(1).emprestado, true)
  } finally {
    conexao.close()
    fechar()
  }
})

test('duas conexões concorrentes registram apenas um empréstimo ativo', { timeout: 15_000 }, async teste => {
  const caminho = arquivoTemporario(teste)
  const biblioteca = criarBiblioteca(caminho, hoje)
  try {
    biblioteca.catalogo.cadastrar({ ...dados, id: 1 })
    biblioteca.circulacao.cadastrarLeitor({ id: 2, nome: 'Ana' })
    biblioteca.circulacao.cadastrarLeitor({ id: 3, nome: 'Bruno' })
    const barreira = new Int32Array(new SharedArrayBuffer(Int32Array.BYTES_PER_ELEMENT))
    let prontos = 0

    const resultados = await Promise.all([2, 3].map(leitorId => new Promise<number>((resolver, rejeitar) => {
      const worker = new Worker(`
        const { workerData, parentPort } = require('node:worker_threads')
        import(workerData.modulo).then(({ criarBiblioteca }) => {
          const { circulacao, fechar } = criarBiblioteca(workerData.caminho)
          const barreira = new Int32Array(workerData.barreira)
          parentPort.postMessage('pronto')
          Atomics.wait(barreira, 0, 0, 5000)
          try {
            circulacao.emprestar(1, workerData.leitorId)
            parentPort.postMessage(201)
          } catch (erro) {
            if (erro.status !== 409) throw erro
            parentPort.postMessage(409)
          } finally {
            fechar()
          }
        })
      `, { eval: true, workerData: { caminho, leitorId, barreira: barreira.buffer, modulo: new URL('../server/biblioteca.ts', import.meta.url).href } })
      teste.after(() => worker.terminate())
      worker.on('error', rejeitar)
      worker.on('message', resultado => {
        if (resultado !== 'pronto') {
          resolver(resultado)
          return
        }
        if (++prontos === 2) {
          Atomics.store(barreira, 0, 1)
          Atomics.notify(barreira, 0)
        }
      })
    })))

    assert.deepEqual(resultados.sort(), [201, 409])
    assert.equal(biblioteca.circulacao.historicoPorLivro(1).length, 1)
  } finally {
    biblioteca.fechar()
  }
})
