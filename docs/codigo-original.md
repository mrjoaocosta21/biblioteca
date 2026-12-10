# Código original e versão anterior

Referência histórica: não compile estes trechos junto de src/.

## Arquivos enviados originalmente

### Book.java

```java
public class Book {
    int id;
    String title;
    String author;
    String category;
    boolean issued;

    public Book(int id, String title, String author, String category) {
        this.id = id;
        this.title = title;
        this.author = author;
        this.category = category;
        this.issued = false;
    }

    public void display() {
        System.out.printf("%-5d | %-20s | %-15s | %-10s | %-6s%n", id, title, author, category,(issued ? "Yes" : "No"));
    }
}
```

### LibraryManagementSystem.java

```java
import java.util.*;

public class LibraryManagementSystem {
    static ArrayList<Book> books = new ArrayList<>();
    static Scanner sc = new Scanner(System.in);
    
    public static void main(String[] args) {
        while (true) {
            System.out.println("\n ***** LIBRARY MANAGEMENT SYSTEM *****");
            System.out.println("1. Add Book");
            System.out.println("2. View All Books");
            System.out.println("3. Search Book");
            System.out.println("4. Issue Book");
            System.out.println("5. Return Books");
            System.out.println("6. Delete Book");
            System.out.println("7. Exit");
            System.out.print("Enter your choice: ");
            int choice = sc.nextInt();
            sc.nextLine(); 

            switch (choice) {
                case 1 -> addBook();
                case 2 -> viewAllBooks();
                case 3 -> searchBook();
                case 4 -> issueBook();
                case 5 -> returnBook();
                case 6 -> deleteBook();
                case 7 -> {
                    System.out.println("Thank you!");
                    sc.close();
                    return;
                }
                default -> System.out.println("Invalid choice.");
            }
            
        }
    }
}
```

### idk.java

```java
static void searchBook() {
    System.out.print("Enter Book ID to search: ");
    int id = sc.nextInt();
    Boolean found = false;
    for (Book b : books) {
        if (b.id == id) {
            b.display();
            found = true;
            break;
        }
    }    
    if (!found) System.out.println("Book not found!");
}

static void issueBook() {
    System.out.print("Enter Book ID to issue:");
    int id = sc.nextInt();
    for (Book b: books) {
        if (b.id == id) {
            if (!b.issued) {
                b.issued = true;
                System.out.println("Book issued successfully!");
            } else {
                System.out.println("Book is already issued!");
            }
            return;
        }
    }
    System.out.println("Book not found!");
}


static void returnBook() {
    System.out.print("Enter Book ID to return:");
    int id = sc.nextInt();
    for (Book b: books) {
        if (b.id == id) {
            b.issued = false;
            System.out.println("Book returned successfully!");
    } else {
        System.out.println("Book was not issued!");
    }
    return;
    }
    System.out.println("Book not found!");
}
```

## Versão Nível 1 (antes da refatoração)

### Book.java

```java
public class Book {
    private final int id;
    private final String title;
    private final String author;
    private final String category;
    private boolean issued;

    // Um novo livro começa disponível para empréstimo.
    public Book(int id, String title, String author, String category) {
        this.id = id;
        this.title = title;
        this.author = author;
        this.category = category;
        this.issued = false;
    }

    public int getId() {
        return id;
    }

    public boolean isIssued() {
        return issued;
    }

    public void setIssued(boolean issued) {
        this.issued = issued;
    }

    // Exibe os dados de um livro.
    public void display() {
        System.out.printf("%-5d | %-25s | %-20s | %-18s | %s%n",
                id, title, author, category,
                issued ? "Emprestado" : "Disponível");
    }
}
```

### LibraryManagementSystem.java

```java
import java.util.ArrayList;
import java.util.Scanner;

public class LibraryManagementSystem {
    private static final ArrayList<Book> books = new ArrayList<>();
    private static final Scanner sc = new Scanner(System.in);

    public static void main(String[] args) {
        while (true) {
            System.out.println("\n===== SISTEMA DE BIBLIOTECA =====");
            System.out.println("1. Cadastrar livro");
            System.out.println("2. Listar livros");
            System.out.println("3. Pesquisar livro");
            System.out.println("4. Emprestar livro");
            System.out.println("5. Devolver livro");
            System.out.println("6. Excluir livro");
            System.out.println("7. Sair");

            // Lê uma opção inteira sem deixar resíduos no Scanner.
            int choice = readInt("Escolha uma opção: ");

            switch (choice) {
                case 1 -> addBook();
                case 2 -> viewAllBooks();
                case 3 -> searchBook();
                case 4 -> issueBook();
                case 5 -> returnBook();
                case 6 -> deleteBook();
                case 7 -> {
                    System.out.println("Sistema encerrado.");
                    sc.close();
                    return;
                }
                default -> System.out.println("Opção inválida.");
            }
        }
    }

    // Cadastra um livro, impedindo IDs repetidos ou não positivos.
    private static void addBook() {
        int id = readInt("ID do livro: ");
        if (id <= 0) {
            System.out.println("O ID deve ser positivo.");
            return;
        }
        if (findBook(id) != null) {
            System.out.println("Já existe um livro com esse ID.");
            return;
        }

        String title = readText("Título: ");
        String author = readText("Autor: ");
        String category = readText("Categoria: ");

        books.add(new Book(id, title, author, category));
        System.out.println("Livro cadastrado com sucesso!");
    }

    private static void viewAllBooks() {
        if (books.isEmpty()) {
            System.out.println("Nenhum livro cadastrado.");
            return;
        }

        printHeader();
        for (Book book : books) {
            book.display();
        }
    }

    private static void searchBook() {
        Book book = findBook(readInt("ID do livro para pesquisar: "));
        if (book == null) {
            System.out.println("Livro não encontrado.");
            return;
        }
        printHeader();
        book.display();
    }

    private static void issueBook() {
        Book book = findBook(readInt("ID do livro para emprestar: "));
        if (book == null) {
            System.out.println("Livro não encontrado.");
        } else if (book.isIssued()) {
            System.out.println("O livro já está emprestado.");
        } else {
            book.setIssued(true);
            System.out.println("Empréstimo realizado com sucesso!");
        }
    }

    private static void returnBook() {
        Book book = findBook(readInt("ID do livro para devolver: "));
        if (book == null) {
            System.out.println("Livro não encontrado.");
        } else if (!book.isIssued()) {
            System.out.println("O livro não está emprestado.");
        } else {
            book.setIssued(false);
            System.out.println("Devolução realizada com sucesso!");
        }
    }

    private static void deleteBook() {
        Book book = findBook(readInt("ID do livro para excluir: "));
        if (book == null) {
            System.out.println("Livro não encontrado.");
        } else {
            books.remove(book);
            System.out.println("Livro excluído com sucesso!");
        }
    }

    // Centraliza a busca por ID para evitar repetir o mesmo laço.
    private static Book findBook(int id) {
        for (Book book : books) {
            if (book.getId() == id) {
                return book;
            }
        }
        return null;
    }

    private static void printHeader() {
        System.out.printf("%-5s | %-25s | %-20s | %-18s | %s%n",
                "ID", "Título", "Autor", "Categoria", "Status");
        System.out.println("-".repeat(90));
    }

    // Lê uma linha por vez para aceitar títulos com espaços.
    private static String readLine(String prompt) {
        System.out.print(prompt);
        if (!sc.hasNextLine()) {
            System.out.println("\nEntrada encerrada.");
            sc.close();
            System.exit(0);
        }
        return sc.nextLine().trim();
    }

    private static int readInt(String prompt) {
        while (true) {
            try {
                return Integer.parseInt(readLine(prompt));
            } catch (NumberFormatException e) {
                System.out.println("Digite um número inteiro válido.");
            }
        }
    }

    private static String readText(String prompt) {
        while (true) {
            String value = readLine(prompt);
            if (!value.isEmpty()) {
                return value;
            }
            System.out.println("O campo não pode ficar vazio.");
        }
    }
}
```
