# 🌱 Desenvolvimento de APIs REST com Spring Boot

> **Curso gratuito, assíncrono e prático** — do protocolo HTTP à API documentada em produção.  
> IDE: Visual Studio Code · Ambiente: Windows · Linguagem: Java + Spring Boot  
> **Pré-requisitos:** [Lógica de Programação com Java](https://github.com/alexandresjunior/curso-logica-java) + [POO com Java](https://github.com/alexandresjunior/curso-poo-java)

---

## 🎯 Sobre o Curso

Este curso ensina a construir **APIs REST profissionais com Spring Boot**, partindo dos fundamentos do protocolo HTTP e chegando a uma API completa, validada, com tratamento de exceções e documentada com Swagger/OpenAPI 3.

O aprendizado é ancorado em exemplos reais: consumindo a API pública **ViaCEP** para entender REST na prática antes de construir a própria API de **Gestão de Clientes e Endereços**.

Ao final você será capaz de:

- Explicar como a web funciona (HTTP, cliente-servidor, JSON)
- Criar projetos Spring Boot do zero com Spring Initializr
- Construir endpoints REST completos (GET, POST, PUT, PATCH, DELETE)
- Aplicar validação de dados com Bean Validation
- Tratar erros de forma padronizada seguindo RFC 7807
- Modelar relacionamentos entre entidades com JPA
- Realizar consultas personalizadas com JPQL, @Query e paginação
- Documentar APIs interativamente com Swagger / OpenAPI 3
- Aplicar boas práticas de design REST

> 📌 **Sobre o MySQL:** este curso usa MySQL como banco de dados. A instalação é coberta no Módulo 03. Os conceitos SQL são introduzidos de forma contextualizada conforme necessário; o curso complementar [Banco de Dados com MySQL](https://github.com/alexandresjunior/curso-mysql) aprofunda o tema.

---

## 📋 Pré-requisitos

| Requisito | Detalhe |
|-----------|---------|
| Java JDK 21 | Já instalado nos cursos anteriores |
| POO | Classes, interfaces, generics, lambdas e streams |
| IDE | Visual Studio Code com Extension Pack for Java |
| MySQL 8.x | Instruções de instalação no Módulo 03 |
| Postman | Instalação no Módulo 03 |

---

## 🗂️ Estrutura do Repositório

```
curso-springboot/
├── 📁 modulos/
│   ├── 01-fundamentos-web/         → HTTP, REST, JSON, ViaCEP na prática
│   ├── 02-spring-introducao/       → Ecossistema Spring, IoC, DI, anotações
│   ├── 03-primeiro-projeto/        → Initializr, estrutura, MySQL, Postman
│   ├── 04-rest-crud/               → Controller, Service, Repository, DTOs
│   ├── 05-validacao-excecoes/      → Bean Validation, Problem Details, handlers
│   ├── 06-relacionamentos/         → @OneToMany, @ManyToOne, @ManyToMany
│   ├── 07-consultas-avancadas/     → JPQL, @Query, Specifications, paginação
│   ├── 08-swagger-documentacao/    → OpenAPI 3, Swagger UI, anotações
│   ├── 09-seguranca-basica/        → Spring Security, autenticação básica
│   └── 10-boas-praticas/           → HATEOAS, versionamento, status codes
├── 📁 projetos/
│   ├── etapa1-setup/               → Projeto base + Hello World
│   ├── etapa2-crud/                → CRUD completo com validação
│   ├── etapa3-relacionamentos/     → Entidades relacionadas + ViaCEP
│   └── etapa4-documentacao/        → API final documentada e segura
├── 📁 exemplos/
│   └── viacep/                     → Consumindo a API ViaCEP
└── 📁 exercicios/
```

---

## 📚 Módulos

| # | Módulo | Tópicos | Duração Est. |
|---|--------|---------|--------------|
| 01 | [Fundamentos da Web](modulos/01-fundamentos-web/README.md) | HTTP, REST, JSON, ViaCEP na prática | ~60 min |
| 02 | [Ecossistema Spring](modulos/02-spring-introducao/README.md) | IoC, DI, Beans, anotações essenciais | ~60 min |
| 03 | [Primeiro Projeto](modulos/03-primeiro-projeto/README.md) | Initializr, estrutura, MySQL, Postman | ~75 min |
| 04 | [CRUD REST Completo](modulos/04-rest-crud/README.md) | Controller, Service, Repository, DTOs | ~90 min |
| 05 | [Validação e Exceções](modulos/05-validacao-excecoes/README.md) | Bean Validation, Problem Details | ~75 min |
| 06 | [Relacionamentos JPA](modulos/06-relacionamentos/README.md) | @OneToMany, @ManyToMany, cascades | ~75 min |
| 07 | [Consultas Avançadas](modulos/07-consultas-avancadas/README.md) | JPQL, @Query, Specifications, paginação | ~75 min |
| 08 | [Swagger / OpenAPI 3](modulos/08-swagger-documentacao/README.md) | springdoc-openapi, anotações, UI | ~60 min |
| 09 | [Segurança Básica](modulos/09-seguranca-basica/README.md) | Spring Security, Basic Auth, JWT intro | ~60 min |
| 10 | [Boas Práticas REST](modulos/10-boas-praticas/README.md) | HATEOAS, versionamento, status codes | ~45 min |
| 🏆 | [Projeto Final](projetos/README.md) | API de Gestão de Clientes — 4 etapas | ~5h |

---

## 🏗️ O Projeto Final — API clientes-api

```
Cliente ────── Endereco (populado via ViaCEP)
    │
    └──── Pedido ────── ItemPedido ────── Produto
```

| Etapa | Entrega | Módulos aplicados |
|-------|---------|-------------------|
| 1 | Projeto configurado, conexão MySQL, Hello World | 01–03 |
| 2 | CRUD completo de Clientes com validação e erros | 04–05 |
| 3 | Relacionamentos + integração ViaCEP + paginação | 06–07 |
| 4 | Documentação Swagger completa + segurança básica | 08–10 |

---

## 🛠️ Stack do Curso

| Ferramenta | Versão | Papel |
|-----------|--------|-------|
| Java JDK | 21 LTS | Linguagem |
| Spring Boot | 3.x | Framework principal |
| Spring Web | 3.x | Camada REST |
| Spring Data JPA | 3.x | Persistência |
| Spring Validation | 3.x | Bean Validation |
| Spring Security | 3.x | Autenticação |
| springdoc-openapi | 2.x | Swagger / OpenAPI 3 |
| MySQL | 8.x | Banco de dados |
| Postman | Atual | Testar endpoints |
| Maven | 3.9+ | Build (embutido) |

---

## 📄 Licença

MIT License — use, compartilhe e adapte com os devidos créditos.

---

<div align="center">
  Feito com 🌱 — <em>porque toda grande aplicação começa com um único endpoint</em>
</div>
