# BookNexus

E-commerce de livros desenvolvido para a disciplina de Laboratório de Engenharia de Software (FATEC).
O cliente compra livros, paga com até vários cartões e cupons e solicita trocas. O administrador
acompanha pedidos, autoriza trocas e analisa as vendas por categoria. Um chatbot com IA generativa
local recomenda livros do catálogo (RNF0044).

Este arquivo explica como montar o ambiente de desenvolvimento, criar e popular o banco,
configurar as credenciais, rodar o chatbot, executar os testes e publicar a aplicação.
Os comandos são para **Windows + PowerShell**, executados na **raiz do projeto**.

---

## 1. Versões utilizadas

| Ferramenta | Versão usada no projeto | Observação |
|---|---|---|
| Java (JDK) | 21 (testado com Azul Zulu 21.0.13) | Obrigatório. `java -version` deve mostrar 21. |
| Maven | 3.9.16 | Não precisa instalar: o projeto traz o wrapper `mvnw.cmd`, que baixa essa versão. |
| Spring Boot | 4.1.0 | Spring MVC, Spring Data JPA (Hibernate), Thymeleaf, Bean Validation. |
| PostgreSQL | 18 (testado com 18.7) | Precisa do cliente `psql` (vem com o instalador do PostgreSQL). |
| Chart.js | carregado por CDN (jsDelivr) | Gráfico de análise de vendas; exige internet no navegador. |
| llama.cpp | release **b12359**, pacote `llama-b12359-bin-win-cpu-x64.zip` | Servidor local do modelo do chatbot (`llama-server.exe`). |
| Modelo de IA | Qwen2.5-1.5B-Instruct, arquivo GGUF `Q4_K_M` (≈ 1,1 GB) | Roda em CPU; não usa chave de API. |
| Python | 3.12 | **Opcional**: só para retreinar o modelo (seção 7). |
| Navegador | Google Chrome ou Firefox atual | |

Hardware recomendado para o chatbot: 8 GB de RAM (16 GB para gravar a apresentação com tudo aberto).

---

## 2. Estrutura do projeto

```
nexus/
├─ src/main/java/br/com/java/nexus/
│  ├─ controller/     Controllers MVC (telas e APIs JSON)
│  ├─ service/        Regras de negócio (pagamento, pedido, troca, análise, chatbot)
│  ├─ repository/     Spring Data JPA (consultas ao banco)
│  └─ model/          Entidades JPA e enums de status
├─ src/main/resources/
│  ├─ templates/      Telas Thymeleaf (cliente/, admin/, auth/)
│  ├─ static/         CSS e JavaScript
│  ├─ chatbot/        Instruções de sistema do modelo (sistema.txt)
│  └─ application.properties
├─ src/test/java/     Testes JUnit
├─ entrega-final/sql/ Scripts do banco (criação, carga e migração)
├─ chatbot/           Scripts do modelo (servidor, exportação, treino, avaliação)
├─ .booknexus-local.properties.example   Modelo do arquivo de configuração local
└─ mvnw.cmd           Maven wrapper
```

---

## 3. Instalação das ferramentas

1. **JDK 21**: instale (por exemplo, [Azul Zulu 21](https://www.azul.com/downloads/?version=java-21-lts) ou
   [Eclipse Temurin 21](https://adoptium.net/)) e confira:

   ```powershell
   java -version
   ```

2. **PostgreSQL 18**: instale pelo [instalador oficial](https://www.postgresql.org/download/windows/) e anote
   a senha do usuário `postgres`. Coloque a pasta `bin` no PATH da sessão para usar o `psql`:

   ```powershell
   $env:Path += ";C:\Program Files\PostgreSQL\18\bin"
   psql --version
   ```

3. **Git** (opcional, para clonar o repositório).

---

## 4. Banco de dados

### 4.1 Criar e popular

Os scripts ficam em `entrega-final/sql/`:

| Arquivo | O que faz |
|---|---|
| `01-criacao-tabelas.txt` | Cria as 16 tabelas, chaves e restrições (gerado a partir das entidades JPA). |
| `02-carga-dados.txt` | Carrega 32 livros, 10 clientes, cupons e 59 pedidos usados na apresentação. |
| `migracao-status-trocado.sql` | Só para bancos criados **antes** de 01/12/2026: libera o status `TROCADO`. |

Execute na ordem. O `psql` pede a senha do `postgres` em cada comando
(ou defina `$env:PGPASSWORD` na sessão).

```powershell
psql -h localhost -U postgres -c "CREATE DATABASE booknexus"
```

```powershell
psql -h localhost -U postgres -d booknexus -v ON_ERROR_STOP=1 -f entrega-final/sql/01-criacao-tabelas.txt
```

```powershell
psql -h localhost -U postgres -d booknexus -v ON_ERROR_STOP=1 -f entrega-final/sql/02-carga-dados.txt
```

Os scripts também podem ser abertos no **pgAdmin** (Query Tool → abrir arquivo → executar), na mesma ordem.

O `01-criacao-tabelas.txt` **recria** as tabelas: se elas já existirem (por exemplo, criadas pela aplicação ao
iniciar, com `ddl-auto=update`), são apagadas com os dados e criadas de novo. Rode sempre os dois scripts, na ordem.

O `02-carga-dados.txt` **recria** os dados da apresentação: antes de inserir, ele esvazia todas as tabelas do
BookNexus e reinicia os IDs, para não conflitar com registros já existentes (por exemplo, um cliente cadastrado
pela tela antes da carga). Por isso pode ser executado de novo sempre que quiser voltar ao estado inicial, mas
apaga o que estiver no banco. Tudo roda numa transação: se algo falhar, nada é alterado.

Conferência rápida (deve retornar 32, 10 e 59):

```powershell
psql -h localhost -U postgres -d booknexus -c "SELECT (SELECT COUNT(*) FROM produtos), (SELECT COUNT(*) FROM clientes), (SELECT COUNT(*) FROM pedidos)"
```

### 4.2 O que a carga contém

- **Catálogo**: 32 livros em 4 categorias (Fantasia, Mistério, Ciência, Romance), o mesmo usado no treino do chatbot.
- **Clientes**: 10 clientes com telefone, endereço de cobrança e entrega e cartões. *Lucas (Fantasia)* e
  *Maria (Mistério)* são os perfis usados para demonstrar a personalização do chat.
- **Cupons**: três cupons de troca, `TROCA10`, `TROCA20` e `TROCA30` (R$ 10,00, R$ 20,00 e R$ 30,00), sem
  cliente vinculado e com usos ilimitados (`maximo_usos` nulo). Cupons sem cliente valem para qualquer cliente,
  então ficam disponíveis para o cliente cadastrado durante a apresentação e continuam válidos depois de usados.
- **Pedidos**: 56 pedidos `ENTREGUE` entre **10/11/2025 e 15/03/2026** (período do gráfico) e 3 pedidos de
  controle que o gráfico não deve contar (05/11/2025, 20/03/2026 e um `CANCELADO`).

O cabeçalho de `02-carga-dados.txt` traz uma sugestão de carrinho e de divisão do pagamento para a demonstração.

### 4.3 Ajuste automático do Hibernate

`application.properties` usa `spring.jpa.hibernate.ddl-auto=update`. Com os scripts acima, o Hibernate
não precisa criar nada; em produção, prefira `validate` (seção 8).

---

## 5. Configuração (credenciais)

Nenhuma senha fica no código. A aplicação lê, nesta ordem de prioridade:

1. variáveis de ambiente;
2. o arquivo local `.booknexus-local.properties` na raiz (ignorado pelo Git);
3. os valores padrão de `src/main/resources/application.properties`.

Crie o arquivo local a partir do exemplo e preencha a senha do PostgreSQL:

```powershell
Copy-Item .booknexus-local.properties.example .booknexus-local.properties
```

```powershell
notepad .booknexus-local.properties
```

| Propriedade no arquivo local | Variável de ambiente | Padrão | Para que serve |
|---|---|---|---|
| — | `BOOKNEXUS_DB_URL` | `jdbc:postgresql://localhost/booknexus` | URL JDBC do banco |
| — | `BOOKNEXUS_DB_USER` | `postgres` | Usuário do banco |
| `booknexus.local.db-password` | `BOOKNEXUS_DB_PASSWORD` | (vazio) | Senha do banco |
| `booknexus.local.chat-endpoint` | `BOOKNEXUS_CHAT_ENDPOINT` | `http://127.0.0.1:8081/v1/chat/completions` | API do servidor do modelo |
| `booknexus.local.chat-model` | `BOOKNEXUS_CHAT_MODEL` | `booknexus-qwen-base` | Alias do modelo carregado |
| — | `BOOKNEXUS_CHAT_TIMEOUT` | `90` | Tempo máximo (segundos) de uma resposta do chat |

**Chaves de API:** o chatbot roda um modelo local pelo llama.cpp, então o projeto não usa chave de nenhum
serviço externo. Se um dia for trocado por uma API paga, a chave deve entrar só por variável de ambiente ou
pelo arquivo local, nunca no código ou no Git.

---

## 6. Executar a aplicação

```powershell
.\mvnw.cmd spring-boot:run
```

Na primeira execução o wrapper baixa o Maven e as dependências (precisa de internet). Quando aparecer
`Started NexusApplication`, abra:

| Endereço | Tela |
|---|---|
| http://localhost:8080/ | Entrada do sistema |
| http://localhost:8080/home | Loja (cliente): escolha o cliente no seletor do topo |
| http://localhost:8080/admin | Painel do administrador |
| http://localhost:8080/admin/dashboard | Gráfico de análise de vendas |
| http://localhost:8080/admin/devolucoes | Solicitações de troca |

Para encerrar, use `Ctrl+C` no terminal.

---

## 7. Chatbot de recomendação (IA local)

A loja funciona sem o chatbot; ele só é necessário para a recomendação na tela `/home`.
Detalhes de arquitetura, treinamento e avaliação estão em [chatbot/README.md](chatbot/README.md).

### 7.1 Arquivos do modelo (fora do Git por causa do tamanho)

Crie as pastas e coloque os arquivos exatamente nestes caminhos:

| Arquivo | Onde obter | Caminho no projeto |
|---|---|---|
| Servidor llama.cpp | [Release b12359](https://github.com/ggml-org/llama.cpp/releases/tag/b12359), pacote `llama-b12359-bin-win-cpu-x64.zip` (extrair) | `chatbot/artifacts/runtime/llama-b12359/llama-server.exe` |
| Modelo base | [Qwen/Qwen2.5-1.5B-Instruct-GGUF](https://huggingface.co/Qwen/Qwen2.5-1.5B-Instruct-GGUF), arquivo `qwen2.5-1.5b-instruct-q4_k_m.gguf` | `chatbot/artifacts/modelos/qwen2.5-1.5b-instruct-q4_k_m.gguf` |
| Adaptador treinado (LoRA) | Enviado no pacote da entrega (≈ 4 MB) | `chatbot/artifacts/piloto/booknexus-lora.gguf` |

```powershell
New-Item -ItemType Directory -Force chatbot\artifacts\runtime, chatbot\artifacts\modelos, chatbot\artifacts\piloto
```

Sem o adaptador, o chatbot funciona com o modelo base (opção `-Base` abaixo); a recomendação continua
restrita ao catálogo, porque o BookNexus filtra os candidatos e valida os IDs devolvidos pelo modelo.

### 7.2 Subir o servidor do modelo

Em um **segundo terminal**, na raiz do projeto:

```powershell
.\chatbot\iniciar-modelo.ps1
```

O script detecta o adaptador em `chatbot/artifacts/piloto`, inicia o `llama-server` em `127.0.0.1:8081`
(CPU, contexto de 4096 tokens) e grava o endpoint e o alias em `.booknexus-local.properties`.
Para usar só o modelo base:

```powershell
.\chatbot\iniciar-modelo.ps1 -Base
```

Se o PowerShell bloquear scripts, libere só para a sessão atual e rode de novo:

```powershell
Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass
```

Mantenha esse terminal aberto. Confira em http://127.0.0.1:8081/health (deve mostrar `"status":"ok"`).
**Reinicie a aplicação** (seção 6) para ela ler o alias gravado pelo script.

### 7.3 Usar

Abra http://localhost:8080/home, escolha um cliente (por exemplo, *Lucas (Fantasia)*) e abra o **Chat**.

---

## 8. Testes automatizados

### 8.1 Testes JUnit

Precisam do banco configurado (seções 4 e 5); não precisam do servidor do modelo.

```powershell
.\mvnw.cmd test
```

Os resultados ficam em `target/surefire-reports/`. Os testes de troca (`DevolucaoFluxoTrocaTest`)
rodam dentro de uma transação desfeita ao final, então não alteram os dados carregados.

### 8.2 Testes de interface (Selenium)

Os cenários automatizados com Selenium (listados no PPT) ficam em `src/test/java` e exigem a
aplicação rodando (seção 6), o banco carregado pela seção 4 e o Google Chrome instalado.

---

## 9. Publicação (deploy)

A aplicação é publicada como um único JAR executável (Tomcat embutido). O servidor precisa de
**Java 21**, acesso a um **PostgreSQL** e, para o chatbot, do **llama-server** com o modelo (seção 7).
Foi validada em ambiente local; os passos abaixo valem para qualquer máquina Windows ou Linux.

### 9.1 Gerar o pacote

```powershell
.\mvnw.cmd clean package -DskipTests
```

O arquivo gerado é `target/nexus-0.0.1-SNAPSHOT.jar`.

### 9.2 Preparar o servidor

1. Instale Java 21 e PostgreSQL (ou use um PostgreSQL gerenciado).
2. Crie o banco e rode `01-criacao-tabelas.txt` e `02-carga-dados.txt` (seção 4).
3. Copie para o servidor o JAR e, se for usar o chatbot, a pasta `chatbot/artifacts` com o servidor do
   llama.cpp da mesma release (`b12359`) para o sistema operacional do servidor, o modelo e o adaptador.
4. Inicie o servidor do modelo ouvindo só em `127.0.0.1`, como na seção 7.2 (no Linux, rode o
   `llama-server` com os mesmos parâmetros mostrados em `chatbot/iniciar-modelo.ps1`).

### 9.3 Configurar e iniciar

Defina as credenciais por variáveis de ambiente (não copie o arquivo local com senhas de desenvolvimento).
Exemplo no PowerShell:

```powershell
$env:BOOKNEXUS_DB_URL = "jdbc:postgresql://SERVIDOR_DO_BANCO:5432/booknexus"
$env:BOOKNEXUS_DB_USER = "booknexus_app"
$env:BOOKNEXUS_DB_PASSWORD = "SENHA_DO_BANCO"
$env:BOOKNEXUS_CHAT_ENDPOINT = "http://127.0.0.1:8081/v1/chat/completions"
$env:BOOKNEXUS_CHAT_MODEL = "ALIAS_IMPRESSO_PELO_iniciar-modelo.ps1"
$env:SPRING_JPA_HIBERNATE_DDL_AUTO = "validate"
java -jar nexus-0.0.1-SNAPSHOT.jar --server.port=8080
```

- `SPRING_JPA_HIBERNATE_DDL_AUTO=validate` faz o Hibernate só conferir o esquema criado pelo script, sem alterá-lo.
- Para rodar como serviço, registre o comando `java -jar` no gerenciador do sistema (serviço do Windows ou
  unidade `systemd` no Linux), com as mesmas variáveis de ambiente.
- Para acesso externo, publique a porta 8080 atrás de um proxy reverso com HTTPS (Nginx, IIS ou o
  balanceador do provedor). O servidor do modelo nunca deve ser exposto à internet.

---

## 10. Problemas comuns

| Sintoma | Causa provável | Solução |
|---|---|---|
| `password authentication failed for user "postgres"` | Senha ausente ou errada | Confira `booknexus.local.db-password` ou `BOOKNEXUS_DB_PASSWORD` (seção 5). |
| `database "booknexus" does not exist` | Banco não criado | Rode a seção 4.1. |
| `Port 8080 was already in use` | Outra instância aberta | Feche a outra execução ou use `--server.port=8090`. |
| `psql` não é reconhecido | PostgreSQL fora do PATH | `$env:Path += ";C:\Program Files\PostgreSQL\18\bin"` |
| `violates check constraint "pedidos_status_check"` ao concluir uma troca | Banco criado antes do status `TROCADO` | Rode `entrega-final/sql/migracao-status-trocado.sql`. |
| Chat responde "O assistente local não conseguiu responder" | `llama-server` parado ou alias diferente | Suba a seção 7.2 e reinicie a aplicação. |
| `iniciar-modelo.ps1` para logo após `llama_server: initializing` | Saída do script redirecionada para arquivo (`*>`) no Windows PowerShell 5.1 | Rode o script sem redirecionar a saída, direto no terminal. |
| Gráfico não aparece | Navegador sem internet (Chart.js vem por CDN) | Conecte o navegador à internet. |
