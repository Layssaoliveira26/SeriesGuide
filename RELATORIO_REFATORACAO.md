# Relatório de refatorações para reúso — SeriesGuide

- Agente/modelo: Claude Code — Claude Opus 5.5 (`claude-opus-5-5`)
- Commit base: `d80704ab561a411d17c9454330930281265b72b8`
- Branch: `refatoracao/claude-opus-5.5`
- Referencial: `llms/REFERENCIAL_REUSO_SOFTWARE.md`
- Caminhos abreviados: `.../` = `app/src/main/java/com/battlelancer/seriesguide/`.

## R1. Paginação por cursor do Hexagon

1. **Título:** `HexagonCursor` e `executeHexagonRequest`.
2. **Objetivo de reúso:** um único mecanismo de paginação e de tratamento de erro para as listas do Hexagon (Cloud).
3. **Práticas:** 2.1 extração e centralização; 2.2 parametrização por função (`onFailure`, `request`).
4. **Problema:** oito laços de download repetiam o controle do cursor (`cursor`, `hasMore…`, `isEmpty(cursor)`) e o mesmo `try/catch` de `IOException` e `IllegalArgumentException` com `logAndReportHexagon`.
5. **Alteração:** `HexagonCursor` guarda o cursor (`applyTo`, `update`, `hasMore`). `executeHexagonRequest` executa a requisição e centraliza o relato do erro. Por ser `inline`, `onFailure` mantém o retorno próprio de cada método (`false` ou `DownloadFlagsResult.FAILED`).
6. **Arquivos/símbolos:**
   - `.../sync/HexagonPaging.kt` (novo): `HexagonCursor`, `executeHexagonRequest`.
   - `HexagonEpisodeSync`: `downloadChangedFlags`, `downloadFlagsByTmdbId`, `downloadFlagsByTvdbId`.
   - `HexagonShowSync`: `downloadShows`, `downloadLegacyShows`.
   - `HexagonMovieSync.download`.
   - `HexagonListsSync`: `download`, `pruneRemovedLists` (só `executeHexagonRequest`).
7. **GoF:** nenhum padrão GoF.
8. **Impactos/limitações:** `HexagonListsSync` encerra o laço quando o cursor é vazio, regra diferente das demais; por isso manteve o próprio cursor. Os uploads capturam só `IOException` e não foram alterados.

## R2. Histórico dos amigos no Trakt

1. **Título:** classe base `TraktFriendsHistoryLoader`.
2. **Objetivo de reúso:** compartilhar o fluxo de busca do último item assistido por cada amigo.
3. **Práticas:** 2.1; 2.2 abstração.
4. **Problema:** `TraktFriendsMovieHistoryLoader` e `TraktFriendsEpisodeHistoryLoader` repetiam credenciais, lista de amigos, validação do slug, consulta do histórico, cabeçalho e ordenação. Mudavam só o tipo do histórico e a montagem do item.
5. **Alteração:** a base executa o fluxo em `loadInBackground`. As subclasses definem `historyType`, `friendHistoryAction` e `buildItem`. O gancho opcional `prepare` carrega dados antes do laço (pôsteres, DAO e preferência de spoilers dos episódios).
6. **Arquivos/símbolos:** `.../shows/history/TraktFriendsHistoryLoader.kt` (novo); `movies/TraktFriendsMovieHistoryLoader` e `shows/history/TraktFriendsEpisodeHistoryLoader` (`buildItem`, `prepare`).
7. **GoF:** Template Method. `loadInBackground` fixa o algoritmo invariante. Os passos variáveis (`historyType`, `buildItem`, `prepare`) ficam nas subclasses.
8. **Impactos/limitações:** a preparação dos episódios continua após a verificação de amigos, como antes. A base fica em `shows.history`, junto de `ShowsHistoryAdapter.Item`.

## R3. Extensões de busca por termo

1. **Título:** classe base `SearchTermExtension`.
2. **Objetivo de reúso:** reutilizar a montagem do termo de busca e a publicação da ação.
3. **Práticas:** 2.1; 2.2.
4. **Problema:** `WebSearchExtension` e `YouTubeExtension` repetiam os dois `onRequest` e o método de publicação. Mudavam só o título e o `Intent`.
5. **Alteração:** a base implementa `onRequest` (episódio e filme) e `publishSearchAction`. As subclasses definem `actionTitle` e `buildSearchIntent`. Uma nova extensão de busca só precisa desses dois membros.
6. **Arquivos/símbolos:** `.../extensions/SearchTermExtension.kt` (novo); `WebSearchExtension`, `YouTubeExtension`.
7. **GoF:** Template Method. `onRequest` define a validação e a publicação; `buildSearchIntent` e `actionTitle` são os passos variáveis.
8. **Impactos/limitações:** nomes das classes e manifest inalterados. Os títulos continuam lidos com `getString` no momento da publicação.

## R4. Mensagens de erro de serviço

1. **Título:** utilitário `ServiceErrorMessages`.
2. **Objetivo de reúso:** uma única regra para "erro genérico do serviço X" e "offline ou erro genérico".
3. **Práticas:** 2.1 (funções puras sobre `Context`).
4. **Problema:** `getString(R.string.api_error_generic, getString(R.string.tmdb|trakt|hexagon))` e o teste `isNetworkConnected` → `R.string.offline` estavam copiados em muitos pontos.
5. **Alteração:** `generic(context, serviceNameResId)` e `genericOrOffline(context, serviceNameResId)`, usados pelos pontos abaixo e pelas novas classes de R5 e R9.
6. **Arquivos/símbolos:**
   - `.../util/ServiceErrorMessages.kt` (novo).
   - `genericOrOffline`: `SimilarMoviesViewModel.postFailedResult`, `SimilarShowsViewModel.postFailedResult`, `ShowsDiscoverLiveData.buildResultFailure`, `TraktCommentsLoader.buildResultFailureWithOfflineCheck`, `MoviesDiscoverLoader.loadInBackground`, `TraktAddLoader.loadInBackground`, `MovieDetailsFragment` (`MovieLoader.Result.Error`), `PeopleFragment` (mensagem de erro), `MovieCollectionViewModel`.
   - `generic`: `MoviesDiscoverLoader.buildErrorResult`, `AddShowTask` (eventos de erro TMDB, Hexagon e Trakt), `TraktComments`, `BaseActionTask.onPostExecute`, `BaseNetworkJob` (três erros).
   - `TraktAddLoader`: `buildResultGenericFailure` removido; novo `buildResultFailure(String)`.
7. **GoF:** nenhum padrão GoF.
8. **Impactos/limitações:** textos idênticos. Em `PeopleFragment`, a mensagem offline passa por `setMessage(CharSequence)` em vez de `setMessage(@StringRes)`. `PersonFragment` (exibe toast) e `AddShowDialogFragment` (dois serviços) ficaram como estavam.

## R5. Requisição do histórico do usuário no Trakt

1. **Título:** `TraktUserHistory.load`.
2. **Objetivo de reúso:** uma única implementação para carregar o histórico do usuário e classificar falhas.
3. **Práticas:** 2.1; 2.2 (generics e chamada fornecida por função).
4. **Problema:** `TraktEpisodeHistoryLoader` (também base de `TraktMovieHistoryLoader`) e `TraktRecentEpisodeHistoryLoader` (também base de `TraktRecentMovieHistoryLoader`) repetiam credenciais, execução, verificação 401, relato de erro e teste offline.
5. **Alteração:** `load<T>(context, action, buildCall)` retorna `Result.Success(entries)` ou `Result.Failure(messageResId)`. `Failure.getMessage` gera o texto, com o erro genérico de R4 quando não há recurso específico. Os quatro loaders passam a usar o mesmo fluxo.
6. **Arquivos/símbolos:** `.../traktapi/TraktUserHistory.kt` (novo); `TraktEpisodeHistoryLoader.loadInBackground` (removidos os dois `buildResultFailure`); `TraktRecentEpisodeHistoryLoader.loadInBackground` (idem).
7. **GoF:** nenhum padrão GoF.
8. **Impactos/limitações:** corpo nulo em resposta bem-sucedida continua sendo erro genérico. Os tipos de lista diferentes dos dois loaders (`HistoryEntry?` e `HistoryEntry`) são atendidos pelo parâmetro genérico.

## R6. Datas relativas para filtros do TMDB

1. **Título:** utilitário `TmdbDates`.
2. **Objetivo de reúso:** uma função para "hoje" e "N dias a partir de hoje" como `TmdbDate`.
3. **Práticas:** 2.1; 2.2 (deslocamento em dias como parâmetro).
4. **Problema:** sete propriedades privadas repetiam `Calendar.add(DAY_OF_MONTH, n)` + `TmdbDate(...)` em três classes.
5. **Alteração:** `TmdbDates.now()` e `TmdbDates.daysFromNow(days)` substituem as propriedades.
6. **Arquivos/símbolos:** `.../tmdbapi/TmdbDates.kt` (novo); `TmdbTools2.getShowsWithNewEpisodes` (removidos `dateNow`, `dateOneWeekAgo`); `TmdbMoviesDataSource.buildMovieListCall` (removidos `dateNow`, `dateOneMonthAgo`, `dateTomorrow`, `dateInOneMonth`); `MoviesDiscoverLoader.loadInBackground` (removidos `dateNow`, `dateOneMonthAgo`).
7. **GoF:** nenhum padrão GoF.
8. **Impactos/limitações:** as datas continuam calculadas a cada uso, no fuso padrão.

## R7. Reúso do construtor de filtros em `getPopularShows`

1. **Título:** remoção dos filtros reaplicados em `TmdbTools2.getPopularShows`.
2. **Objetivo de reúso:** usar `discoverTvBuilder` como única fonte dos filtros de descoberta de séries.
3. **Práticas:** 2.5 reúso de ativo existente; 2.1.
4. **Problema:** `getPopularShows` chamava `discoverTvBuilder` e repetia os filtros de ano, idioma original e provedores de streaming que ele já aplicava.
5. **Alteração:** o método mantém só o que é próprio (`sort_by(POPULARITY_DESC)`). Mudanças nos filtros passam a valer em um só lugar para as duas listas.
6. **Arquivos/símbolos:** `.../tmdbapi/TmdbTools2.kt`: `getPopularShows`.
7. **GoF:** nenhum padrão GoF.
8. **Impactos/limitações:** os setters de `DiscoverTvBuilder` atribuem campos; a segunda chamada repetia os mesmos valores. A requisição gerada não deve mudar.

## R8. Fonte de dados de descoberta de séries parametrizada

1. **Título:** `DiscoverShowsDataSource`.
2. **Objetivo de reúso:** uma única classe para qualquer lista de descoberta do TMDB.
3. **Práticas:** 2.2 parametrização por função.
4. **Problema:** `ShowsPopularDataSource` e `ShowsNewEpisodesDataSource` eram iguais, exceto pela ação de log e pelo método de `TmdbTools2` chamado.
5. **Alteração:** a nova classe recebe `action` e a função `loadPage`. O `ShowsDiscoverPagingViewModel` cria as duas listas com lambdas. As duas subclasses foram removidas.
6. **Arquivos/símbolos:** `.../shows/search/discover/DiscoverShowsDataSource.kt` (novo); `ShowsDiscoverPagingViewModel.buildDiscoverDataSource`; removidos `ShowsPopularDataSource.kt` e `ShowsNewEpisodesDataSource.kt`.
7. **GoF:** Strategy (na forma de função). `BaseShowResultsDataSource` é o contexto; `loadPage` é a estratégia de carga da página, escolhida pelo ViewModel conforme `DiscoverShowsLink`.
8. **Impactos/limitações:** textos de `action` preservados. `ShowSearchDataSource` continua como subclasse própria.

## R9. Resultados de paginação somente para frente

1. **Título:** utilitário `ForwardPaging`.
2. **Objetivo de reúso:** compartilhar páginas, erros e `refreshKey` entre `PagingSource` paginados por número.
3. **Práticas:** 2.1; 2.2 (generics).
4. **Problema:** `BaseShowResultsDataSource` e `TmdbMoviesDataSource` repetiam `getRefreshKey`, a página vazia, a página com próxima chave e os erros genérico/offline embrulhados em `IOException`.
5. **Alteração:** `ForwardPaging.emptyPage`, `page`, `error` e `refreshKey`, genéricos no tipo do item. As mensagens vêm de R4.
6. **Arquivos/símbolos:** `.../util/ForwardPaging.kt` (novo); `BaseShowResultsDataSource` (`load`, `buildResultGenericFailure`, `getRefreshKey`; removido `buildResultOffline`); `TmdbMoviesDataSource` (`load`, `buildResultGenericFailure`, `getRefreshKey`; removidos `buildResultEmpty`, `buildResultOffline`).
7. **GoF:** nenhum padrão GoF.
8. **Impactos/limitações:** a página vazia continua com as duas chaves nulas. Os `PagingSource` gerados pelo Room não paginam por número e não foram alterados.

## R10. Atualização de listas de filmes em `MovieJob`

1. **Título:** lista e operação como parâmetros de `MovieJob`.
2. **Objetivo de reúso:** uma única implementação de "adicionar ou remover filme de uma lista" para os jobs.
3. **Práticas:** 2.1; 2.2 parametrização.
4. **Problema:** `MovieCollectionJob`, `MovieWatchlistJob` e `MovieWatchedJob` implementavam `applyDatabaseUpdate` com o mesmo `if/else` de `addToList`/`removeFromList`, mudando só `MovieTools.Lists`.
5. **Alteração:** `MovieJob` recebe `list` e `isAddingToList` e implementa `applyDatabaseUpdate` (agora privado). As subclasses só informam ação, plays e lista no construtor.
6. **Arquivos/símbolos:** `.../jobs/movies/MovieJob.kt` (construtor, `applyDatabaseUpdate`); `MovieCollectionJob`, `MovieWatchlistJob`, `MovieWatchedJob` (corpos removidos).
7. **GoF:** nenhum padrão GoF.
8. **Impactos/limitações:** `applyDatabaseUpdate` deixou de ser ponto de extensão. Um job com outra atualização exigiria reintroduzir o gancho.

## R11. Regra de plays após mudança de flag do episódio

1. **Título:** `EpisodeTools.getPlaysAfterFlagChange`.
2. **Objetivo de reúso:** uma única regra de plays para jobs de episódio, temporada e série.
3. **Práticas:** 2.1 (função pura).
4. **Problema:** `EpisodeWatchedJob`, `SeasonWatchedJob` e `ShowWatchedJob` repetiam o mesmo `when` (pular mantém, assistir soma 1, não assistido zera).
5. **Alteração:** a regra foi para `EpisodeTools`. Os três `getPlaysForNetworkJob` a chamam. `ShowWatchedJob` rejeita `SKIPPED` antes, como antes.
6. **Arquivos/símbolos:** `.../shows/episodes/EpisodeTools.kt`: `getPlaysAfterFlagChange`; `getPlaysForNetworkJob` em `EpisodeWatchedJob`, `SeasonWatchedJob` e `ShowWatchedJob`.
7. **GoF:** nenhum padrão GoF.
8. **Impactos/limitações:** a regra ainda precisa espelhar as atualizações do banco em `SgEpisode2Helper`; essa ligação continua só documentada.

## Resumo

- Total de refatorações implementadas: **11**.
- Diff (código, sem este relatório): 45 arquivos (35 alterados, 8 novos, 2 removidos); 824 inserções e 974 remoções.
- O projeto **não foi compilado**. **Nenhum teste** e nenhuma ferramenta de análise ou de métricas foram executados. Nenhuma alteração foi validada por build ou testes. A verificação foi feita só por leitura e `grep`.
- O `AGENTS.md` do projeto pede para não adicionar linhas de atribuição ao commit; a mensagem segue a instrução do estudo, que exige `Co-Authored-By`.
- As classificações acima são análise própria do agente e serão avaliadas de forma independente.
