# `core/database`

> **Layer:** core — fork-owned; a codegen target
> **Corpus surface:** `CORE_DATABASE.md`
> **Measured:** 229 Kotlin files, 17 test files

## Codegen contracts owned here

| annotation | processor | generates |
|---|---|---|
| `@DbEntity` | `database-ksp` | config/AppDatabase |
| `@DbDao` | `database-ksp` | di/GeneratedDaoBindings |
| `@DbConverters` | `database-ksp` | di/GeneratedConverterBindings |

Declared in [`../../CONTRACT.yaml`](../../CONTRACT.yaml); that file is the machine-verified SoT and this table is its human projection.

## Principal types

`AccountDao`, `AccountEntity`, `ActualDisbursementDateEntity`, `AddressConfiguration`, `AddressTemplate`, `ApiResponseCacheDao`, `ApiResponseCacheEntity`, `BalanceSnapshotDao`, `BalanceSnapshotEntity`, `BudgetDao`, `BudgetEntity`, `CategorySpendRow`, `CenterAccounts`, `CenterDao`  …and 189 more

<!-- scaffold:end -->

## Notes

_Authored prose below this marker is preserved by the scaffolder._

<!-- api-docs:begin module=core/database sha=eb851b8c23cf0ccfc6675a481a08b10364dcbb0c -->
## API reference

_Generated from `core/database` at tree `eb851b8c23cf` by `scripts/docs/api-docs-gen.sh`._
_Do not hand-edit inside this block — re-run the generator. Authored prose belongs outside it._

### `core/database/src/commonMain/kotlin/kpt/core/database/cache/dao/ApiResponseCacheDao.kt`

```kotlin
interface ApiResponseCacheDao
```
Room queries for api response cache rows.

<details><summary>Used in the template — <code>core/data/src/commonTest/kotlin/kpt/core/data/client/ClientRepositoryTest.kt:114</code></summary>

```kotlin

    private val cacheRows = MutableStateFlow<Map<String, ApiResponseCacheEntity>>(emptyMap())
    private val cache = object : ApiResponseCacheDao {
        override fun observe(cacheKey: String) = cacheRows.map { it[cacheKey] }
        override fun observeByPrefix(
            prefix: String,
        ) = cacheRows.map { rows -> rows.filterKeys { it.startsWith(prefix) }.values.toList() }
```

</details>

- `fun observe(cacheKey: String): Flow<ApiResponseCacheEntity?>` — Observes the `api_response_cache` row whose `cacheKey` is `cacheKey`.
- `fun observeByPrefix(prefix: String): Flow<List<ApiResponseCacheEntity>>` — Every cached response under one prefix, re-emitting on any write to the table — the read side of `deleteByPrefix`.
- `suspend fun save(cacheKey: String, payload: String, fetchedAtMs: Long)` — Caches `payload` under `cacheKey`, fetched at `fetchedAtMs`: inserts the row, or updates it in place. One SQL upsert (`ON CONFLICT … DO UPDATE`), not Room `@Upsert`, which runs an INSERT that fails on the existing key and then an UPDATE.
- `suspend fun delete(cacheKey: String)` — Deletes the `api_response_cache` rows whose `cacheKey` is `cacheKey`.
- `suspend fun deleteByPrefix(prefix: String)` — Drop every cached response under one prefix — the seam a feature uses to invalidate its own reads after a write, without knowing which keys exist.
- `suspend fun deleteAll()` — Deletes every `api_response_cache` row.

### `core/database/src/commonMain/kotlin/kpt/core/database/cache/entity/ApiResponseCacheEntity.kt`

```kotlin
data class ApiResponseCacheEntity(
```
One row per cached read — the offline backing for reads that have no table of their own. The app's entity reads (clients, centers, loans, savings) each own a real Room table, because the app queries and relates them.

<details><summary>Used in the template — <code>core/data/src/commonTest/kotlin/kpt/core/data/client/ClientRepositoryTest.kt:113</code></summary>

```kotlin
    // ---- core/database ----

    private val cacheRows = MutableStateFlow<Map<String, ApiResponseCacheEntity>>(emptyMap())
    private val cache = object : ApiResponseCacheDao {
        override fun observe(cacheKey: String) = cacheRows.map { it[cacheKey] }
        override fun observeByPrefix(
            prefix: String,
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/center/converter/CenterTypeConverters.kt`

```kotlin
class CenterTypeConverters
```
Room column converters for center fields.

### `core/database/src/commonMain/kotlin/kpt/core/database/center/dao/CenterDao.kt`

```kotlin
interface CenterDao
```
Room queries for center rows.

<details><summary>Used in the template — <code>core/store/src/commonMain/kotlin/kpt/core/store/center/CenterStore.kt:48</code></summary>

```kotlin
fun provideCenterStore(
    service: CenterApi,
    dao: CenterDao,
): Store<OwnerScope, List<Center>> = StoreFactory.createStore(
    // Walks EVERY page, not just the first — a single `limit = 100` call hid every centre past the first
    // hundred. The directory needs the whole list for the A–Z rail and a complete offline cache.
    fetcher = Fetcher.of { _: OwnerScope ->
```

</details>

- `suspend fun saveCenter(center: CenterEntity)` — Saves `center`, replacing any row with the same key.
- `suspend fun saveLoanAccount(loanAccount: LoanAccountEntity)` — Saves `loanAccount`, replacing any row with the same key.
- `suspend fun saveSavingsAccount(savingsAccount: SavingsAccountEntity)` — Saves `savingsAccount`, replacing any row with the same key.
- `suspend fun saveMemberLoanAccount(loanAccount: LoanAccountEntity)` — Saves `loanAccount`, replacing any row with the same key.
- `suspend fun saveCenterPayload(centerPayload: CenterPayloadEntity)` — Saves `centerPayload`, replacing any row with the same key.
- `suspend fun updateCenterPayload(centerPayload: CenterPayloadEntity)` — Updates the stored row of `centerPayload`.
- `suspend fun deleteCenterPayloadById(id: Int)` — Deletes the `CenterPayload` rows whose `id` is `id`.
- `fun readAllCenters(): Flow<List<CenterEntity>>` — Observes the `Center` rows.
- `fun getCentersByOwner(ownerId: Int): Flow<List<CenterEntity>>` — Observes the `Center` rows owned by `ownerId` — the signed-in officer's roster scope. Read by the owner-scoped `centers` store (`@StoreProvider(scope = Owner)`).
- `fun readAllCenterPayload(): Flow<List<CenterPayloadEntity>>` — Observes the `CenterPayload` rows.
- `fun getCenterAssociateGroups(centerId: Int): Flow<List<GroupEntity>>` — Observes the `GroupTable` rows whose `centerId` is `centerId`.
- `suspend fun saveCenterWithDate(center: CenterEntity)` — Persist a center, deriving its split date columns from `activationDate`. Was `CenterDaoHelper.saveCenter`.
- `val id = center.id`
- `val date = if (center.activationDate.size >= 3 && id != null)`
  _…more members; read the file._

### `core/database/src/commonMain/kotlin/kpt/core/database/center/entity/CenterAccounts.kt`

```kotlin
data class CenterAccounts(
```
Created by mayankjindal on 11/07/17.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/offline/impl/OfflineSyncEngine.kt:107</code></summary>

```kotlin
    @FromStore(AppStoreIds.CenterGetCenterWithGroupMembersAndCollectionMeetingCalendar)
    val centre: Store<Int, CenterWithAssociations>,
    @FromStore(AppStoreIds.CenterGetCenterAccounts) val centreAccounts: Store<Int, CenterAccounts>,
    @FromStore(AppStoreIds.CenterItem) val centreItem: MutableStore<Int, Center>,
    @FromStore(AppStoreIds.CenterGetCentrePinpointLocations) val centreLocation: Store<Int, List<CentreLocation>>,
    @FromStore(AppStoreIds.GroupGetGroupWithAssociations) val group: Store<Int, GroupWithAssociations>,
    @FromStore(AppStoreIds.GroupGetGroup) val groupRow: Store<Int, Group>,
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/center/entity/CenterDateEntity.kt`

```kotlin
data class CenterDateEntity(
```
Room row for a center date.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/center/converter/CenterTypeConverters.kt:25</code></summary>

```kotlin
    /** Stores a `CenterDateEntity?` in a JSON column. */
    @ColumnTypeConverter
    fun fromCenterDate(centerDate: CenterDateEntity?): String? {
        return centerDate?.let { Json.encodeToString(it) }
    }

    /** Reads a `CenterDateEntity?` back from the JSON column it is stored in. */
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/center/entity/CenterEntity.kt`

```kotlin
data class CenterEntity(
```
Room row for a center.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/center/dao/CenterDao.kt:34</code></summary>

```kotlin

    /** Saves `center`, replacing any row with the same key. */
    @Insert(entity = CenterEntity::class, onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveCenter(center: CenterEntity)

    /** Saves `loanAccount`, replacing any row with the same key. */
    @Insert(onConflict = OnConflictStrategy.REPLACE, entity = LoanAccountEntity::class)
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/center/entity/CenterPayloadEntity.kt`

```kotlin
data class CenterPayloadEntity(
```
Room row for a center payload.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/center/dao/CenterDao.kt:50</code></summary>

```kotlin

    /** Saves `centerPayload`, replacing any row with the same key. */
    @Insert(onConflict = OnConflictStrategy.REPLACE, entity = CenterPayloadEntity::class)
    suspend fun saveCenterPayload(centerPayload: CenterPayloadEntity)

    /** Updates the stored row of `centerPayload`. */
    @Update(entity = CenterPayloadEntity::class, onConflict = OnConflictStrategy.NONE)
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/center/entity/CenterWithAssociations.kt`

```kotlin
data class CenterWithAssociations(
```
Created by ishankhanna on 28/06/14.

<details><summary>Used in the template — <code>feature/center/src/commonMain/kotlin/kpt/feature/center/detail/CenterDetailScreen.kt:130</code></summary>

```kotlin
    groupsClickable: Boolean = true,
    canActivate: Boolean = false,
    meeting: ScreenState<CenterWithAssociations> = ScreenState.Loading,
    summary: ScreenState<CenterInfo> = ScreenState.Loading,
    canAddSavingsAccount: Boolean = false,
) {
    Scaffold(
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/charge/converter/ChargeTypeConverters.kt`

```kotlin
object ChargeTypeConverters
```
Room column converters for charge fields.

- `fun fromChargeTimeType(type: ChargeTimeTypeEntity?): String?` — Stores a `ChargeTimeTypeEntity?` in a JSON column.
- `fun toChargeTimeType(json: String?): ChargeTimeTypeEntity?` — Reads a `ChargeTimeTypeEntity?` back from the JSON column it is stored in.
- `fun fromChargeCalculationType(type: ChargeCalculationTypeEntity?): String?` — Stores a `ChargeCalculationTypeEntity?` in a JSON column.
- `fun toChargeCalculationType(json: String?): ChargeCalculationTypeEntity?` — Reads a `ChargeCalculationTypeEntity?` back from the JSON column it is stored in.
- `fun fromClientChargeCurrency(currency: ClientChargeCurrencyEntity?): String?` — Stores a `ClientChargeCurrencyEntity?` in a JSON column.
- `fun toClientChargeCurrency(json: String?): ClientChargeCurrencyEntity?` — Reads a `ClientChargeCurrencyEntity?` back from the JSON column it is stored in.

### `core/database/src/commonMain/kotlin/kpt/core/database/charge/dao/ChargeDao.kt`

```kotlin
interface ChargeDao
```
Created by Pronay Sarker on 14/02/2025 (3:32 PM) Every query is scoped by the OWNER (`resourceType` + `resourceId`), which is also the leading half of the table's primary key — see `ChargesEntity`.

<details><summary>Used in the template — <code>core/store/src/commonMain/kotlin/kpt/core/store/charge/ChargeStore.kt:64</code></summary>

```kotlin
fun provideChargeStore(
    service: ChargeApi,
    dao: ChargeDao,
): Store<ChargeKey, List<Charges>> = StoreFactory.createStore(
    fetcher = Fetcher.of { key: ChargeKey ->
        if (key.resourceType == CLIENTS) {
            service.getListOfClientCharges(resourceType = CLIENTS, resourceId = key.resourceId).pageItems
```

</details>

- `fun observeCharges(resourceType: String, resourceId: Int): Flow<List<ChargesEntity>>` — Observes the `Charges` rows whose `resourceType` is `resourceType` and `resourceId` is `resourceId`.
- `fun observeCharge(resourceType: String, resourceId: Int, chargeId: Int): Flow<ChargesEntity?>` — Observes one charge of a resource.
- `suspend fun insertAllCharges(charges: List<ChargesEntity>)` — Saves `charges`, replacing rows with the same key.
- `suspend fun deleteCharges(resourceType: String, resourceId: Int)` — Deletes the `Charges` rows whose `resourceType` is `resourceType` and `resourceId` is `resourceId`.
- `suspend fun deleteCharge(resourceType: String, resourceId: Int, chargeId: Int)` — Deletes one charge of a resource.
- `suspend fun deleteAllCharges()` — What the logout purge reaches through the charge store's `deleteAll`.
- `suspend fun replaceCharges(resourceType: String, resourceId: Int, charges: List<ChargesEntity>)` — A fetch is the server's WHOLE list for the owner, so a row it no longer contains was deleted and must leave the table — an upsert-only write kept a waived or deleted charge on screen.
- `suspend fun upsertCharge(resourceType: String, resourceId: Int, charge: ChargesEntity) =` — One charge, stamped with its owner.

### `core/database/src/commonMain/kotlin/kpt/core/database/charge/entity/ChargeCalculationTypeEntity.kt`

```kotlin
data class ChargeCalculationTypeEntity(
```
A COLUMN, not a table. This is embedded in its parent entity and persisted by a `@ColumnTypeConverter` as a JSON string.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/charge/converter/ChargeTypeConverters.kt:37</code></summary>

```kotlin
    /** Stores a `ChargeCalculationTypeEntity?` in a JSON column. */
    @ColumnTypeConverter
    fun fromChargeCalculationType(type: ChargeCalculationTypeEntity?): String? {
        return type?.let { Json.encodeToString(it) }
    }

    /** Reads a `ChargeCalculationTypeEntity?` back from the JSON column it is stored in. */
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/charge/entity/ChargeTimeTypeEntity.kt`

```kotlin
data class ChargeTimeTypeEntity(
```
A COLUMN, not a table. This is embedded in its parent entity and persisted by a `@ColumnTypeConverter` as a JSON string.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/charge/converter/ChargeTypeConverters.kt:25</code></summary>

```kotlin
    /** Stores a `ChargeTimeTypeEntity?` in a JSON column. */
    @ColumnTypeConverter
    fun fromChargeTimeType(type: ChargeTimeTypeEntity?): String? {
        return type?.let { Json.encodeToString(it) }
    }

    /** Reads a `ChargeTimeTypeEntity?` back from the JSON column it is stored in. */
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/charge/entity/ChargesEntity.kt`

```kotlin
data class ChargesEntity(
```
Created by nellyk on 2/15/2016. ## Keyed by OWNER + id, not by id Client, loan and savings charges are three different Fineract tables (`m_client_charge`, `m_loan_charge`, `m_savings_account_charge`), so their ids coincide freely.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/charge/dao/ChargeDao.kt:35</code></summary>

```kotlin
    /** Observes the `Charges` rows whose `resourceType` is `resourceType` and `resourceId` is `resourceId`. */
    @Query("SELECT * FROM Charges WHERE resourceType = :resourceType AND resourceId = :resourceId")
    fun observeCharges(resourceType: String, resourceId: Int): Flow<List<ChargesEntity>>

    /** Observes one charge of a resource. */
    @Query(
        "SELECT * FROM Charges WHERE resourceType = :resourceType AND resourceId = :resourceId " +
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/charge/entity/ClientChargeCurrencyEntity.kt`

```kotlin
data class ClientChargeCurrencyEntity(
```
A COLUMN, not a table. This is embedded in its parent entity and persisted by a `@ColumnTypeConverter` as a JSON string.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/charge/converter/ChargeTypeConverters.kt:49</code></summary>

```kotlin
    /** Stores a `ClientChargeCurrencyEntity?` in a JSON column. */
    @ColumnTypeConverter
    fun fromClientChargeCurrency(currency: ClientChargeCurrencyEntity?): String? {
        return currency?.let { Json.encodeToString(it) }
    }

    /** Reads a `ClientChargeCurrencyEntity?` back from the JSON column it is stored in. */
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/checkerinbox/dao/CheckerInboxDao.kt`

```kotlin
interface CheckerInboxDao
```
Room queries for checker inbox rows.

<details><summary>Used in the template — <code>core/store/src/commonMain/kotlin/kpt/core/store/checkerinbox/CheckerInboxStore.kt:35</code></summary>

```kotlin
fun provideCheckerInboxStore(
    service: CheckerInboxApi,
    dao: CheckerInboxDao,
): Store<Unit, List<CheckerTask>> = StoreFactory.createStore(
    fetcher = Fetcher.of { _: Unit -> service.getCheckerList() },
    sourceOfTruth = SourceOfTruth.of(
        // `[]` for no rows, not null-for-empty: Store5 emits NOTHING when a reader goes from rows
```

</details>

- `fun observeAll(): Flow<List<CheckerTaskEntity>>` — Observe the pending queue, newest first. Emits on every change.
- `fun observeById(id: Int): Flow<CheckerTaskEntity?>` — Observe one task. Emits `null` once it is approved/rejected and purged.
- `suspend fun getById(id: Int): CheckerTaskEntity?` — One-shot read for non-reactive callers.
- `suspend fun upsertAll(tasks: List<CheckerTaskEntity>)` — Inserts `tasks`, or replaces rows with the same key.
- `suspend fun deleteById(id: Int)` — A decided task leaves the queue — the server is the authority on what remains.
- `suspend fun deleteAll()` — Deletes every `checker_tasks` row.
- `suspend fun replaceAll(tasks: List<CheckerTaskEntity>)` — Make the table EXACTLY the server's pending queue. The store's writer used `upsertAll` alone, so a task decided elsewhere (the web app, another checker) stayed pending here for good.

### `core/database/src/commonMain/kotlin/kpt/core/database/checkerinbox/entity/CheckerTaskEntity.kt`

```kotlin
data class CheckerTaskEntity(
```
A maker-checker task awaiting approval. Cached so a field officer can REVIEW the pending queue offline; the approve/reject actions themselves stay online-only (D1 — an authorisation decision must reach Fineract to be real).

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/checkerinbox/dao/CheckerInboxDao.kt:27</code></summary>

```kotlin
    /** Observe the pending queue, newest first. Emits on every change. */
    @Query("SELECT * FROM checker_tasks ORDER BY madeOnDate DESC")
    fun observeAll(): Flow<List<CheckerTaskEntity>>

    /** Observe one task. Emits `null` once it is approved/rejected and purged. */
    @Query("SELECT * FROM checker_tasks WHERE id = :id LIMIT 1")
    fun observeById(id: Int): Flow<CheckerTaskEntity?>
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/checkerinbox/mapper/CheckerTaskMapper.kt`

```kotlin
fun CheckerTaskEntity.toDomain(): CheckerTask = CheckerTask(
```
The entity columns are nullable because Fineract omits them on partially-processed tasks; the domain type is not, so the read direction substitutes empty rather than widening the domain.

```kotlin
fun CheckerTask.toEntity(): CheckerTaskEntity = CheckerTaskEntity(
```
Maps the domain task to its stored row.

### `core/database/src/commonMain/kotlin/kpt/core/database/client/converter/ClientOptionsTypeConverters.kt`

```kotlin
class ClientOptionsTypeConverters
```
Room column converters for client options fields.

### `core/database/src/commonMain/kotlin/kpt/core/database/client/converter/ClientTypeConverters.kt`

```kotlin
class ClientTypeConverters
```
Room column converters for client fields.

### `core/database/src/commonMain/kotlin/kpt/core/database/client/dao/ClientAddressIdentifierDao.kt`

```kotlin
interface ClientAddressIdentifierDao
```
Client addresses and identifiers.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/client/dao/ClientDao.kt:34</code></summary>

```kotlin
    ClientDataTableDao,
    ClientPayloadDao,
    ClientAddressIdentifierDao {
    /** Saves `client`, replacing any row with the same key. */
    @Insert(onConflict = OnConflictStrategy.REPLACE, entity = ClientEntity::class)
    suspend fun insertClient(client: ClientEntity)
```

</details>

- `suspend fun insertAddress(address: ClientAddressEntity)` — Saves `address`, replacing any row with the same key.
- `suspend fun insertAddresses(addresses: List<ClientAddressEntity>)` — Saves `addresses`, replacing rows with the same key.
- `fun getAddressesByClientId(clientId: Int): Flow<List<ClientAddressEntity>>` — Observes the `ClientAddress` rows whose `clientID` is `clientId`.
- `fun getAddressById(addressId: Int): Flow<ClientAddressEntity?>` — Observes the `ClientAddress` row whose `addressId` is `addressId`.
- `suspend fun deleteAddressesByClientId(clientId: Int)` — Deletes the `ClientAddress` rows whose `clientID` is `clientId`.
- `fun searchAddressesByQuery(query: String): Flow<List<ClientAddressEntity>>` — Observes the addresses with any text field matching `query`, a LIKE pattern.
- `suspend fun insertIdentifiers(identifiers: List<ClientIdentifierEntity>)` — Saves `identifiers`, replacing rows with the same key.
- `fun getIdentifiersByClientId(clientId: Int): Flow<List<ClientIdentifierEntity>>` — Observes the `ClientIdentifier` rows whose `clientId` is `clientId`.
- `suspend fun deleteIdentifiersByClientId(clientId: Int)` — Deletes the `ClientIdentifier` rows whose `clientId` is `clientId`.
- `fun searchIdentifiersByQuery(query: String): Flow<List<ClientIdentifierEntity>>` — Observes the identifiers with any text field matching `query`, a LIKE pattern.
- `suspend fun replaceIdentifiersForClients(identifiers: List<ClientIdentifierEntity>)` — Replace every identifier belonging to the touched clients.
- `val valid = identifiers.filter { it.clientId != null }`

### `core/database/src/commonMain/kotlin/kpt/core/database/client/dao/ClientDao.kt`

```kotlin
interface ClientDao :
```
Room queries for client rows.

<details><summary>Used in the template — <code>core/store/src/commonMain/kotlin/kpt/core/store/client/ClientStore.kt:53</code></summary>

```kotlin
fun provideClientStore(
    service: ClientApi,
    dao: ClientDao,
): Store<OwnerScope, List<Client>> = StoreFactory.createStore(
    // Walks EVERY page, not just the first. `getAllClients(offset=0, limit=100)` kept one page, so an
    // office with >100 clients showed only 100 (mifos-bank-1 has 1,113). The directory needs the whole
    // roster for the A–Z fast-scroll rail and a complete offline cache, so we assemble all pages. The
```

</details>

- `suspend fun insertClient(client: ClientEntity)` — Saves `client`, replacing any row with the same key.
- `fun getAllClients(): Flow<List<ClientEntity>>` — Observes the `Client` rows.
- `fun getClientsByGroupId(groupId: Int): Flow<List<ClientEntity>>` — Observes the `Client` rows whose `groupId` is `groupId`.
- `fun getClientsByOwner(ownerId: Int): Flow<List<ClientEntity>>` — Observes the `Client` rows owned by `ownerId` — the records-scoping read path. `ownerId` is the `OwnerScope` id (see `SignedInOwner`).
- `fun getClientByClientId(clientId: Int): Flow<ClientEntity?>` — Observes the `Client` row whose `id` is `clientId`.
- `suspend fun deleteClientById(clientId: Int)` — Per-key clear for the `clientRow` write store.
- `suspend fun deleteAllClients()` — The roster store's `deleteAll` — what the logout purge reaches the `Client` table through.
- `suspend fun insertLoanAccount(loanAccount: LoanAccountEntity)` — Saves `loanAccount`, replacing any row with the same key.
- `suspend fun insertSavingsAccount(savingsAccount: SavingsAccountEntity)` — Saves `savingsAccount`, replacing any row with the same key.
- `fun getLoanAccountsByClientId(clientId: Long): Flow<List<LoanAccountEntity>>` — Observes the `LoanAccountEntity` rows whose `clientId` is `clientId`.
- `fun getSavingsAccountsByClientId(clientId: Long): Flow<List<SavingsAccountEntity>>` — Observes the `SavingsAccount` rows whose `clientId` is `clientId`.
- `const val GENDER_OPTIONS = "genderOptions"` — The option type of genders.
- `const val CLIENT_TYPE_OPTIONS = "clientTypeOptions"` — The option type of client types.
- `const val CLIENT_CLASSIFICATION_OPTIONS = "clientClassificationOptions"` — The option type of client classifications.
  _…more members; read the file._

### `core/database/src/commonMain/kotlin/kpt/core/database/client/dao/ClientDataTableDao.kt`

```kotlin
interface ClientDataTableDao
```
Datatable header/value rows that ride along a client template.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/client/dao/ClientDao.kt:32</code></summary>

```kotlin
interface ClientDao :
    ClientTemplateOptionsDao,
    ClientDataTableDao,
    ClientPayloadDao,
    ClientAddressIdentifierDao {
    /** Saves `client`, replacing any row with the same key. */
    @Insert(onConflict = OnConflictStrategy.REPLACE, entity = ClientEntity::class)
```

</details>

- `suspend fun insertColumnHeader(columnHeader: ColumnHeader)` — Saves `columnHeader`, replacing any row with the same key.
- `suspend fun insertColumnValue(columnValue: ColumnValue)` — Saves `columnValue`, replacing any row with the same key.
- `suspend fun deleteDataTables()` — Deletes every `DataTable` row.
- `suspend fun deleteColumnHeaders()` — Deletes every `ColumnHeader` row.
- `suspend fun deleteColumnValues()` — Deletes every `ColumnValue` row.
- `fun getDatatableByTableName(tableName: String): Flow<List<DataTableEntity>>` — Observes the `DataTable` rows whose `applicationTableName` is `tableName`.
- `fun getColumnHeadersByTableName(tableName: String): Flow<List<ColumnHeader>>` — Observes the `ColumnHeader` rows whose `registeredTableName` is `tableName`.
- `fun getColumnValuesByTableName(tableName: String): Flow<List<ColumnValue>>` — Observes the `ColumnValue` rows whose `registeredTableName` is `tableName`.
- `suspend fun insertDataTable(dataTable: DataTableEntity)` — Saves `dataTable`, replacing any row with the same key.
- `suspend fun replaceDataTables(dataTables: List<DataTableEntity>)` — Replace every datatable (and its headers/values) — cleared ONCE, then rewritten.

### `core/database/src/commonMain/kotlin/kpt/core/database/client/dao/ClientPayloadDao.kt`

```kotlin
interface ClientPayloadDao
```
Offline client payload queue.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/client/dao/ClientDao.kt:33</code></summary>

```kotlin
    ClientTemplateOptionsDao,
    ClientDataTableDao,
    ClientPayloadDao,
    ClientAddressIdentifierDao {
    /** Saves `client`, replacing any row with the same key. */
    @Insert(onConflict = OnConflictStrategy.REPLACE, entity = ClientEntity::class)
    suspend fun insertClient(client: ClientEntity)
```

</details>

- `suspend fun insertClientPayload(clientPayload: ClientPayloadEntity)` — Saves `clientPayload`, replacing any row with the same key.
- `suspend fun insertDataTablePayload(dataTablePayloads: DataTablePayload)` — Saves `dataTablePayloads`, replacing any row with the same key.
- `fun getAllClientPayload(): Flow<List<ClientPayloadEntity>>` — Observes the `ClientPayload` rows.
- `fun getDataTablePayloadByCreationTime(clientCreationTime: Long): Flow<List<DataTablePayload>>` — Observes the `DataTablePayload` rows whose `clientCreationTime` is `clientCreationTime`.
- `suspend fun deleteClientPayloadById(id: Int)` — Deletes the `ClientPayload` rows whose `id` is `id`.
- `suspend fun deleteDataTablePayloadByCreationTime(clientCreationTime: Long)` — Deletes the `DataTablePayload` rows whose `clientCreationTime` is `clientCreationTime`.
- `suspend fun updateDatabaseClientPayload(clientPayload: ClientPayloadEntity)` — Updates the stored row of `clientPayload`.
- `suspend fun deleteClientPayloadWithData(id: Int, clientCreationTime: Long)` — Drop an offline client payload together with the datatable rows queued alongside it. Was `ClientDaoHelper.deleteAndUpdatePayloads` — now atomic, so a half-deleted payload cannot be replayed on the next sync.
- `fun observeClientPayload(id: Int): Flow<ClientPayloadEntity?>` — One queued offline client, for the write store's source of truth.
- `suspend fun deleteAllClientPayloads()` — The logout purge for the offline client queue — a capture must not outlive its officer.

### `core/database/src/commonMain/kotlin/kpt/core/database/client/dao/ClientTemplateOptionsDao.kt`

```kotlin
interface ClientTemplateOptionsDao
```
Client template + option-table reads/writes.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/client/dao/ClientDao.kt:31</code></summary>

```kotlin
@Dao
interface ClientDao :
    ClientTemplateOptionsDao,
    ClientDataTableDao,
    ClientPayloadDao,
    ClientAddressIdentifierDao {
    /** Saves `client`, replacing any row with the same key. */
```

</details>

- `suspend fun insertClientsTemplate(clientsTemplate: ClientsTemplateEntity)` — Saves `clientsTemplate`, replacing any row with the same key.
- `suspend fun insertOfficeOptions(officeOptions: List<OfficeOptionsEntity>)` — Saves `officeOptions`, replacing rows with the same key.
- `suspend fun insertStaffOptions(staffOptions: List<StaffOptionsEntity>)` — Saves `staffOptions`, replacing rows with the same key.
- `suspend fun insertSavingProductOptions(savingProductOptions: List<SavingProductOptionsEntity>)` — Saves `savingProductOptions`, replacing rows with the same key.
- `suspend fun insertOption(options: OptionsEntity)` — Saves `options`, replacing any row with the same key.
- `suspend fun insertInterestTypes(interestTypes: List<InterestTypeEntity>)` — Saves `interestTypes`, replacing rows with the same key.
- `suspend fun getClientsTemplate(): ClientsTemplateEntity` — Reads the `ClientsTemplate` row.
- `fun getOfficeOptions(): Flow<List<OfficeOptionsEntity>>` — Observes the `ClientTemplateOfficeOptions` rows.
- `fun getStaffOptions(): Flow<List<StaffOptionsEntity>>` — Observes the `ClientTemplateStaffOptions` rows.
- `fun getSavingProductOptions(): Flow<List<SavingProductOptionsEntity>>` — Observes the `ClientTemplateSavingProductsOptions` rows.
- `fun getOptions(optionType: String): Flow<List<OptionsEntity>>` — Observes the `ClientTemplateOptions` rows whose `optionType` is `optionType`.
- `fun getAllInterestType(): Flow<List<InterestTypeEntity>>` — Observes the `ClientTemplateInterest` rows.

### `core/database/src/commonMain/kotlin/kpt/core/database/client/entity/AddressTemplate.kt`

```kotlin
data class AddressTemplate(
```
Server template for an address: the options its form offers.

<details><summary>Used in the template — <code>feature/client/src/commonMain/kotlin/kpt/feature/client/addaddress/ClientAddAddressScreen.kt:130</code></summary>

```kotlin
internal fun ClientAddAddressContent(
    state: ClientAddAddressState,
    template: ScreenState<AddressTemplate>,
    onAction: (ClientAddAddressAction) -> Unit,
    modifier: Modifier = Modifier,
    scaffoldPadding: PaddingValues = PaddingValues(),
    offeredDraft: SavedFormDraft? = null,
```

</details>

```kotlin
data class AddressConfiguration(
```
An address configuration.

<details><summary>Used in the template — <code>feature/client/src/commonTest/kotlin/kpt/feature/client/createnew/CreateNewClientPrefillTest.kt:68</code></summary>

```kotlin
            clientsTemplate = MutableStateFlow(ScreenState.Content(template)),
            // Address block off — not under test, but the VM reads both streams.
            addressConfiguration = MutableStateFlow(ScreenState.Content(AddressConfiguration(enabled = false))),
            addressTemplate = MutableStateFlow(ScreenState.Content(AddressTemplate())),
        ),
        commands = FakeClientCommandRepository(),
        drafts = FakeFormDraftRepository(),
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/client/entity/ClientAccounts.kt`

```kotlin
data class ClientAccounts(
```
The loan and savings accounts of a client.

<details><summary>Used in the template — <code>feature/client/src/commonMain/kotlin/kpt/feature/client/general/ClientGeneralViewModel.kt:124</code></summary>

```kotlin
 * numbers under the officer without anyone asking for it.
 */
internal fun performanceHistory(accounts: ClientAccounts): PerformanceHistory {
    val loans = accounts.loanAccounts
    val savings = accounts.savingsAccounts

    return PerformanceHistory(
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/client/entity/ClientAddressEntity.kt`

```kotlin
data class ClientAddressEntity(
```
Room row for a client address.

<details><summary>Used in the template — <code>feature/client/src/commonMain/kotlin/kpt/feature/client/address/ClientAddressScreen.kt:129</code></summary>

```kotlin
@Composable
internal fun ClientAddressContent(
    addresses: ScreenState<List<ClientAddressEntity>>,
    onAction: (ClientAddressAction) -> Unit,
    modifier: Modifier = Modifier,
    /**
     * Insets from the host [AppScaffold]'s top bar.
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/client/entity/ClientClassificationEntity.kt`

```kotlin
data class ClientClassificationEntity(
```
A COLUMN, not a table. This is embedded in its parent entity and persisted by a `@ColumnTypeConverter` as a JSON string.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/client/converter/ClientOptionsTypeConverters.kt:28</code></summary>

```kotlin
    /** Stores a `ClientClassificationEntity?` in a JSON column. */
    @ColumnTypeConverter
    fun fromClientClassificationEntity(clientClassification: ClientClassificationEntity?): String? {
        return clientClassification?.let { Json.encodeToString(it) }
    }

    /** Reads a `ClientClassificationEntity?` back from the JSON column it is stored in. */
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/client/entity/ClientDateEntity.kt`

```kotlin
data class ClientDateEntity(
```
Room row for a client date.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/charge/entity/ChargesEntity.kt:71</code></summary>

```kotlin

    /** The date the charge is due. */
    val chargeDueDate: ClientDateEntity? = null,

    /** The date the amount is due. */
    val dueDate: List<Int>? = null,
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/client/entity/ClientEntity.kt`

```kotlin
data class ClientEntity(
```
Room row for a client.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/client/dao/ClientDao.kt:36</code></summary>

```kotlin
    ClientAddressIdentifierDao {
    /** Saves `client`, replacing any row with the same key. */
    @Insert(onConflict = OnConflictStrategy.REPLACE, entity = ClientEntity::class)
    suspend fun insertClient(client: ClientEntity)

    /** Observes the `Client` rows. */
    @Query("SELECT * FROM Client")
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/client/entity/ClientGenderEntity.kt`

```kotlin
data class ClientGenderEntity(
```
A COLUMN, not a table. This is embedded in its parent entity and persisted by a `@ColumnTypeConverter` as a JSON string.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/client/converter/ClientTypeConverters.kt:76</code></summary>

```kotlin
    /** Stores a `ClientGenderEntity?` in a JSON column. */
    @ColumnTypeConverter
    fun fromClientGenderEntity(gender: ClientGenderEntity?): String? {
        return gender?.let { Json.encodeToString(it) }
    }

    /** Reads a `ClientGenderEntity?` back from the JSON column it is stored in. */
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/client/entity/ClientIdentifierEntity.kt`

```kotlin
data class ClientIdentifierEntity(
```
Room row for a client identifier.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/client/dao/ClientAddressIdentifierDao.kt:60</code></summary>

```kotlin

    /** Saves `identifiers`, replacing rows with the same key. */
    @Insert(onConflict = OnConflictStrategy.REPLACE, entity = ClientIdentifierEntity::class)
    suspend fun insertIdentifiers(identifiers: List<ClientIdentifierEntity>)

    /** Observes the `ClientIdentifier` rows whose `clientId` is `clientId`. */
    @Query("SELECT * FROM ClientIdentifier WHERE clientId = :clientId")
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/client/entity/ClientPayloadEntity.kt`

```kotlin
data class ClientPayloadEntity(
```
Room row for a client payload.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/client/dao/ClientPayloadDao.kt:24</code></summary>

```kotlin
interface ClientPayloadDao {
    /** Saves `clientPayload`, replacing any row with the same key. */
    @Insert(onConflict = OnConflictStrategy.REPLACE, entity = ClientPayloadEntity::class)
    suspend fun insertClientPayload(clientPayload: ClientPayloadEntity)

    /** Saves `dataTablePayloads`, replacing any row with the same key. */
    @Insert(entity = DataTablePayload::class, onConflict = OnConflictStrategy.REPLACE)
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/client/entity/ClientStatusEntity.kt`

```kotlin
data class ClientStatusEntity(
```
A COLUMN, not a table. This is embedded in its parent entity and persisted by a `@ColumnTypeConverter` as a JSON string.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/center/entity/CenterEntity.kt:66</code></summary>

```kotlin

    /** The record's Fineract status. */
    val status: ClientStatusEntity? = null,

    /** True when the record is active. */
    val active: Boolean? = null,
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/client/entity/ClientTypeEntity.kt`

```kotlin
data class ClientTypeEntity(
```
A COLUMN, not a table. This is embedded in its parent entity and persisted by a `@ColumnTypeConverter` as a JSON string.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/client/converter/ClientTypeConverters.kt:88</code></summary>

```kotlin
    /** Stores a `ClientTypeEntity?` in a JSON column. */
    @ColumnTypeConverter
    fun fromClientTypeEntity(clientType: ClientTypeEntity?): String? {
        return clientType?.let { Json.encodeToString(it) }
    }

    /** Reads a `ClientTypeEntity?` back from the JSON column it is stored in. */
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/client/entity/ClientsTemplateEntity.kt`

```kotlin
data class ClientsTemplateEntity(
```
Room row for the new-client template.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/client/dao/ClientDao.kt:156</code></summary>

```kotlin
     */
    @Transaction
    suspend fun saveClientTemplate(clientsTemplate: ClientsTemplateEntity) {
        insertClientsTemplate(clientsTemplate)
        clientsTemplate.officeOptions?.let { insertOfficeOptions(it) }
        clientsTemplate.staffOptions?.let { insertStaffOptions(it) }
        clientsTemplate.savingProductOptions?.let { insertSavingProductOptions(it) }
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/client/entity/InterestTypeEntity.kt`

```kotlin
data class InterestTypeEntity(
```
Room row for an interest type.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/client/converter/ClientOptionsTypeConverters.kt:76</code></summary>

```kotlin
    /** Stores a `List<InterestTypeEntity>` in a JSON column. */
    @ColumnTypeConverter
    fun fromListInterestType(date: List<InterestTypeEntity>): String {
        return date.let { Json.encodeToString(it) }
    }

    /** Reads a `List<InterestTypeEntity>` back from the JSON column it is stored in. */
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/client/entity/OfficeOptionsEntity.kt`

```kotlin
data class OfficeOptionsEntity(
```
Room row for an office offered by the client template.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/client/converter/ClientOptionsTypeConverters.kt:40</code></summary>

```kotlin
    /** Stores a `List<OfficeOptionsEntity>` in a JSON column. */
    @ColumnTypeConverter
    fun fromListOfficeOptions(date: List<OfficeOptionsEntity>): String {
        return date.let { Json.encodeToString(it) }
    }

    /** Reads a `List<OfficeOptionsEntity>` back from the JSON column it is stored in. */
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/client/entity/OptionsEntity.kt`

```kotlin
data class OptionsEntity(
```
Room row for one client-template option.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/client/converter/ClientOptionsTypeConverters.kt:64</code></summary>

```kotlin
    /** Stores a `List<OptionsEntity>` in a JSON column. */
    @ColumnTypeConverter
    fun fromListOptions(date: List<OptionsEntity>): String {
        return date.let { Json.encodeToString(it) }
    }

    /** Reads a `List<OptionsEntity>` back from the JSON column it is stored in. */
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/client/entity/PageItem.kt`

```kotlin
data class PageItem(
```
Created by ishankhanna on 09/02/14.

### `core/database/src/commonMain/kotlin/kpt/core/database/client/entity/SavingProductOptionsEntity.kt`

```kotlin
data class SavingProductOptionsEntity(
```
Room row for a savings product offered by the client template.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/client/converter/ClientOptionsTypeConverters.kt:88</code></summary>

```kotlin
    /** Stores a `List<SavingProductOptionsEntity>` in a JSON column. */
    @ColumnTypeConverter
    fun fromListSavingProductOptions(date: List<SavingProductOptionsEntity>): String {
        return date.let { Json.encodeToString(it) }
    }

    /** Reads a `List<SavingProductOptionsEntity>` back from the JSON column it is stored in. */
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/client/entity/StaffOptionsEntity.kt`

```kotlin
data class StaffOptionsEntity(
```
Room row for a staff member offered by the client template.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/client/converter/ClientOptionsTypeConverters.kt:52</code></summary>

```kotlin
    /** Stores a `List<StaffOptionsEntity>` in a JSON column. */
    @ColumnTypeConverter
    fun fromListStaffOptions(date: List<StaffOptionsEntity>): String {
        return date.let { Json.encodeToString(it) }
    }

    /** Reads a `List<StaffOptionsEntity>` back from the JSON column it is stored in. */
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/collectionsheet/converter/CollectionSheetTypeConverters.kt`

```kotlin
class CollectionSheetTypeConverters
```
Room column converters for collection sheet fields.

### `core/database/src/commonMain/kotlin/kpt/core/database/collectionsheet/dao/CollectionSheetDao.kt`

```kotlin
interface CollectionSheetDao
```
Room queries for collection sheet rows.

<details><summary>Used in the template — <code>core/store/src/commonMain/kotlin/kpt/core/store/collectionsheet/CollectionSheetStore.kt:36</code></summary>

```kotlin
fun provideCollectionSheetStore(
    service: CollectionSheetApi,
    dao: CollectionSheetDao,
): Store<CollectionSheetKey, List<CenterDetailModel>> = StoreFactory.createStore(
    fetcher = Fetcher.of { key: CollectionSheetKey ->
        service.fetchCenterDetails(
            format = key.dateFormat,
```

</details>

- `fun observeAll(): Flow<List<CenterDetailEntity>>` — Observes the `collection_sheet_center_details` rows, ordered by `staffName`.
- `fun observeForStaff(staffId: Int): Flow<CenterDetailEntity?>` — The roster is read per staff member — that is the only access path the UI has.
- `suspend fun getForStaff(staffId: Int): CenterDetailEntity?` — Reads the `collection_sheet_center_details` row whose `staffId` is `staffId`.
- `suspend fun upsertAll(details: List<CenterDetailEntity>)` — Inserts `details`, or replaces rows with the same key.
- `suspend fun deleteForStaff(staffId: Int)` — Deletes the `collection_sheet_center_details` rows whose `staffId` is `staffId`.
- `suspend fun deleteAll()` — Deletes every `collection_sheet_center_details` row.

### `core/database/src/commonMain/kotlin/kpt/core/database/collectionsheet/entity/CenterDetail.kt`

```kotlin
data class CenterDetail(
```
Created by Tarun on 25-07-2017.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/collectionsheet/CollectionSheetRepository.kt:33</code></summary>

```kotlin
        meetingDate: String,
        scope: CoroutineScope,
    ): ScreenDataStream<List<CenterDetail>>

    /**
     * The individual collection sheet for one (office, staff, date) request — network first, and
     * offline the last sheet generated for it. A sheet with no loan due is still CONTENT here; a screen
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/collectionsheet/entity/CenterDetailEntity.kt`

```kotlin
data class CenterDetailEntity(
```
A staff member's centre-meeting roster — the ONE cacheable read on the collection-sheet API.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/collectionsheet/dao/CollectionSheetDao.kt:26</code></summary>

```kotlin
    /** Observes the `collection_sheet_center_details` rows, ordered by `staffName`. */
    @Query("SELECT * FROM collection_sheet_center_details ORDER BY staffName ASC")
    fun observeAll(): Flow<List<CenterDetailEntity>>

    /** The roster is read per staff member — that is the only access path the UI has. */
    @Query("SELECT * FROM collection_sheet_center_details WHERE staffId = :staffId LIMIT 1")
    fun observeForStaff(staffId: Int): Flow<CenterDetailEntity?>
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/collectionsheet/entity/ClientCollectionSheet.kt`

```kotlin
data class ClientCollectionSheet(
```
Created by Tarun on 06-07-2017.

<details><summary>Used in the template — <code>feature/collectionsheet/src/commonMain/kotlin/kpt/feature/collectionsheet/ui/run/CollectionRunViewModel.kt:308</code></summary>

```kotlin
}

private fun List<kpt.core.model.collectionsheet.ClientCollectionSheet>.toPeople() = mapNotNull { c ->
    val loans = c.loans.orEmpty().filter { it.amountDue > 0.0 }.map { it.toLoanDue() }
    if (loans.isEmpty()) null else PersonDue(c.clientId, c.clientName.orEmpty().toNameCase(), loans)
}
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/collectionsheet/entity/CollectionSheetResponse.kt`

```kotlin
data class CollectionSheetResponse(
```
Created by Tarun on 25-07-2017.

<details><summary>Used in the template — <code>feature/collectionsheet/src/commonMain/kotlin/kpt/feature/collectionsheet/ui/run/CollectionRunViewModel.kt:130</code></summary>

```kotlin
                    copy(
                        sheet = sheet.fold(
                            onSuccess = { ScreenState.Content((it ?: CollectionSheetResponse()).toRunSheet()) },
                            onFailure = { ScreenState.Error(it) },
                        ),
                    )
                }
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/collectionsheet/entity/GroupCollectionSheet.kt`

```kotlin
data class GroupCollectionSheet(
```
Created by Tarun on 25-07-2017.

<details><summary>Used in the template — <code>feature/home/src/commonTest/kotlin/kpt/feature/home/dashboard/HomeViewModelTest.kt:210</code></summary>

```kotlin
        val sheet = CollectionSheetResponse(
            groups = listOf(
                GroupCollectionSheet(
                    clients = mutableListOf(
                        ClientCollectionSheet(clientId = 5, loans = arrayListOf(loanDue(1200.0))),
                        ClientCollectionSheet(clientId = 6, loans = arrayListOf(loanDue(800.0))),
                        ClientCollectionSheet(clientId = 7, loans = arrayListOf(loanDue(0.0))),
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/collectionsheet/entity/IndividualCollectionSheet.kt`

```kotlin
data class IndividualCollectionSheet(
```
Created by Tarun on 06-07-2017.

<details><summary>Used in the template — <code>feature/collectionsheet/src/commonMain/kotlin/kpt/feature/collectionsheet/ui/run/CollectionRunViewModel.kt:106</code></summary>

```kotlin
                        sheet = when (s) {
                            is ScreenState.Content -> ScreenState.Content(s.data.toRunSheet(), s.fetchedAt)
                            ScreenState.Empty -> ScreenState.Content(IndividualCollectionSheet().toRunSheet())
                            else -> s.withoutData()
                        },
                    )
                }
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/collectionsheet/entity/MeetingFallCalendar.kt`

```kotlin
data class MeetingFallCalendar(
```
Created by Tarun on 25-07-2017. `@Serializable` because it is both the wire shape of `GET centers?meetingDate=` and the JSON the `meetingFallCenters` column holds.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/collectionsheet/converter/CollectionSheetTypeConverters.kt:23</code></summary>

```kotlin
    /** Stores a `List<MeetingFallCalendar>?` in a JSON column. */
    @ColumnTypeConverter
    fun fromMeetingFallCalendarList(meetings: List<MeetingFallCalendar>?): String =
        Json.encodeToString(meetings ?: emptyList())

    /** Reads a `List<MeetingFallCalendar>` back from the JSON column it is stored in. */
    @ColumnTypeConverter
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/collectionsheet/entity/SavingsCollectionSheet.kt`

```kotlin
data class SavingsCollectionSheet(
```
Created by Tarun on 31-07-17.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/collectionsheet/entity/ClientCollectionSheet.kt:32</code></summary>

```kotlin

    /** The savings accounts. */
    var savings: ArrayList<SavingsCollectionSheet> = ArrayList(),
)
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/collectionsheet/mapper/CenterDetailMapper.kt`

```kotlin
fun CenterDetailEntity.toDomain(): CenterDetail = CenterDetail(
```
Maps the stored row to its domain model.

```kotlin
fun CenterDetail.toEntity(): CenterDetailEntity = CenterDetailEntity(
```
Maps the domain model to its stored row.

### `core/database/src/commonMain/kotlin/kpt/core/database/config/DatabaseConfig.kt`

```kotlin
object DatabaseConfig
```
Fork-unique database naming — generated by syncForkConfig from app-profile/app.yaml.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/di/DatabaseModule.kt:24</code></summary>

```kotlin
 */
internal val appDatabaseNaming = DatabaseNaming(
    fileName = DatabaseConfig.NAME,
    desktopDirName = DatabaseConfig.DESKTOP_DIR_NAME,
)

/**
```

</details>

- `const val NAME = "com_mifos_mifosxdroid.db"` — On-disk SQLite file name (appId-derived).
- `const val DESKTOP_DIR_NAME = "MifosXDroid"` — Desktop (JVM) data directory under the OS app-data root (app_name-derived).

### `core/database/src/commonMain/kotlin/kpt/core/database/config/ForkDatabaseConfig.kt`

```kotlin
object ForkDatabaseConfig
```
The fork's Room schema version. `owner: fork` — PRESERVED across `/kmp-project-template-sync`. GENERATED from `app-profile/migration-ledger.yaml#version` by `./gradlew syncForkConfig`; do not hand-edit.

<details><summary>Used in the template — <code>core/database/src/desktopTest/kotlin/kpt/core/database/migration/LatestMigrationUpgradeTest.kt:46</code></summary>

```kotlin
    @Test
    fun theNewestSchemaExportDiffersFromThePreviousOne() {
        val previous = ForkDatabaseConfig.VERSION - 1
        // An identical pair means the older export was overwritten by the newer schema (re-exported after an entity
        // was added at the old version): the migration between them is generated empty and upgraded devices crash.
        // Only the newest edge is checked — 13.json and 14.json are already identical in the shipped history.
        assertNotEquals(
```

</details>

- `const val VERSION = 23` — The Room schema version of the fork's database.

### `core/database/src/commonMain/kotlin/kpt/core/database/converter/DueDateConverter.kt`

```kotlin
class DueDateConverter
```
Room column converter for due dates.

### `core/database/src/commonMain/kotlin/kpt/core/database/converter/ListTypeConverters.kt`

```kotlin
class ListTypeConverters
```
Room column converters for list and map fields.

### `core/database/src/commonMain/kotlin/kpt/core/database/converter/ServerTypesConverters.kt`

```kotlin
class ServerTypesConverters
```
Room column converters for server-type enums.

### `core/database/src/commonMain/kotlin/kpt/core/database/datatable/converter/DataTableTypeConverters.kt`

```kotlin
object DataTableTypeConverters
```
Room column converters for data table fields.

- `fun fromDataTable(date: DataTableEntity?): String?` — Stores a `DataTableEntity?` in a JSON column.
- `fun toDataTable(json: String?): DataTableEntity?` — Reads a `DataTableEntity?` back from the JSON column it is stored in.
- `fun fromListDataTable(date: List<DataTableEntity>): String` — Stores a `List<DataTableEntity>` in a JSON column.
- `fun toListDataTable(json: String): List<DataTableEntity>` — Reads a `List<DataTableEntity>` back from the JSON column it is stored in.
- `fun fromListColumnValue(date: List<ColumnValue>): String` — Stores a `List<ColumnValue>` in a JSON column.
- `fun toListColumnValue(json: String?): List<ColumnValue>` — Reads a `List<ColumnValue>` back from the JSON column it is stored in.
- `fun fromListColumnHeader(date: List<ColumnHeader>): String` — Stores a `List<ColumnHeader>` in a JSON column.
- `fun toListColumnHeader(json: String?): List<ColumnHeader>` — Reads a `List<ColumnHeader>` back from the JSON column it is stored in.
- `fun fromListDataTablePayload(date: List<DataTablePayload>): String` — Stores a `List<DataTablePayload>` in a JSON column.
- `fun toListDataTablePayload(json: String?): List<DataTablePayload>` — Reads a `List<DataTablePayload>` back from the JSON column it is stored in.

### `core/database/src/commonMain/kotlin/kpt/core/database/datatable/dao/ColumnValueDao.kt`

```kotlin
interface ColumnValueDao
```
Room queries for column value rows.

- `suspend fun insert(columnValue: ColumnValue)` — Saves `columnValue`, replacing any row with the same key.
- `suspend fun update(columnValue: ColumnValue)` — Updates the stored row of `columnValue`.
- `suspend fun delete(columnValue: ColumnValue)` — Deletes the stored row of `columnValue`.
- `suspend fun getColumnValue(id: Int): ColumnValue?` — Reads the `ColumnValue` row whose `id` is `id`.

### `core/database/src/commonMain/kotlin/kpt/core/database/datatable/dao/DataTableDao.kt`

```kotlin
interface DataTableDao
```
`DataTable` had an entity and no DAO, so the registered-datatable list had no offline path at all — every screen that needed it went to the network or did without.

<details><summary>Used in the template — <code>core/store/src/commonMain/kotlin/kpt/core/store/datatable/DataTableStore.kt:34</code></summary>

```kotlin
fun provideDataTableStore(
    service: DataTableApi,
    dao: DataTableDao,
): Store<String, List<DataTable>> = StoreFactory.createStore(
    fetcher = Fetcher.of { appTable: String -> service.getTableOf(appTable) },
    sourceOfTruth = SourceOfTruth.of(
        reader = { appTable: String -> dao.observeForAppTable(appTable).map { rows -> rows.map { it.toModel() } } },
```

</details>

- `fun observeForAppTable(appTable: String): Flow<List<DataTableEntity>>` — Observes the data tables registered against `appTable`, by registered name.
- `suspend fun deleteForAppTable(appTable: String)` — Deletes the `DataTable` rows whose `applicationTableName` is `appTable`.
- `suspend fun insertAll(tables: List<DataTableEntity>)` — Saves `tables`, replacing rows with the same key.
- `suspend fun replaceForAppTable(appTable: String, tables: List<DataTableEntity>)` — Replace rather than upsert: the primary key is auto-generated, so re-inserting a fetched list would append a second copy of every row instead of refreshing it.
- `suspend fun deleteAll()` — Deletes every `DataTable` row.

### `core/database/src/commonMain/kotlin/kpt/core/database/datatable/dao/EntityDatatableCheckDao.kt`

```kotlin
interface EntityDatatableCheckDao
```
Offline cache of the tenant's entity-datatable checks — a single global list, so a loan can be started with the right datatables for its product out of signal.

<details><summary>Used in the template — <code>core/store/src/commonMain/kotlin/kpt/core/store/datatable/EntityDatatableChecksStore.kt:38</code></summary>

```kotlin
fun provideEntityDatatableChecksStore(
    service: DataTableApi,
    dao: EntityDatatableCheckDao,
): Store<Unit, List<EntityDatatableCheck>> = StoreFactory.createStore(
    fetcher = Fetcher.of { _: Unit ->
        service.getEntityDatatableChecks().pageItems.map { it.toDomain() }
    },
```

</details>

- `fun observeAll(): Flow<List<EntityDatatableCheckEntity>>` — Observes every cached check.
- `suspend fun insertAll(checks: List<EntityDatatableCheckEntity>)` — Saves `checks`.
- `suspend fun replaceAll(checks: List<EntityDatatableCheckEntity>)` — Replace rather than upsert: the primary key is auto-generated, so re-inserting a fetched list would append a second copy of every row instead of refreshing it.
- `suspend fun deleteAll()` — Deletes every cached check.

### `core/database/src/commonMain/kotlin/kpt/core/database/datatable/entity/ColumnHeader.kt`

```kotlin
data class ColumnHeader(
```
One column of a data table.

<details><summary>Used in the template — <code>feature/client/src/commonMain/kotlin/kpt/feature/client/createnew/ClientDataTableFields.kt:83</code></summary>

```kotlin
@Composable
private fun DataTableFieldInput(
    column: ColumnHeader,
    value: String,
    error: DataTableFieldError?,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/datatable/entity/ColumnValue.kt`

```kotlin
data class ColumnValue(
```
One allowed value of a data-table column.

<details><summary>Used in the template — <code>feature/client/src/commonMain/kotlin/kpt/feature/client/createnew/ClientDataTableSectionsPreview.kt:36</code></summary>

```kotlin
            dataTableColumnName = "occupation",
            columnDisplayType = "CODELOOKUP",
            columnValues = listOf(ColumnValue(id = 41, value = "Farmer"), ColumnValue(id = 42, value = "Trader")),
        ),
    ),
)
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/datatable/entity/DataTableEntity.kt`

```kotlin
data class DataTableEntity(
```
Room row for a data table.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/client/dao/ClientDataTableDao.kt:44</code></summary>

```kotlin
    /** Observes the `DataTable` rows whose `applicationTableName` is `tableName`. */
    @Query("SELECT * FROM DataTable where applicationTableName = :tableName")
    fun getDatatableByTableName(tableName: String): Flow<List<DataTableEntity>>

    /** Observes the `ColumnHeader` rows whose `registeredTableName` is `tableName`. */
    @Query("SELECT * FROM ColumnHeader WHERE registeredTableName = :tableName")
    fun getColumnHeadersByTableName(tableName: String): Flow<List<ColumnHeader>>
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/datatable/entity/DataTablePayload.kt`

```kotlin
data class DataTablePayload(
```
Request body for a data-table row.

<details><summary>Used in the template — <code>feature/client/src/commonMain/kotlin/kpt/feature/client/createnew/ClientDataTables.kt:106</code></summary>

```kotlin
    tables: List<DataTable>,
    values: Map<DataTableField, String>,
): List<DataTablePayload> = tables.mapNotNull { table ->
    val name = table.registeredTableName ?: return@mapNotNull null
    val data = buildMap<String, Any> {
        // A DATE column is read with the payload's own format, so it is declared with it.
        put("dateFormat", ApiDateFormatter.DATE_FORMAT)
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/datatable/entity/EntityDatatableCheckEntity.kt`

```kotlin
data class EntityDatatableCheckEntity(
```
Room row for one entity-datatable check, cached so a loan can be started offline.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/datatable/dao/EntityDatatableCheckDao.kt:31</code></summary>

```kotlin
    /** Observes every cached check. */
    @Query("SELECT * FROM EntityDatatableCheck")
    fun observeAll(): Flow<List<EntityDatatableCheckEntity>>

    /** Saves `checks`. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(checks: List<EntityDatatableCheckEntity>)
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/debts/converter/DebtTypeConverters.kt`

```kotlin
class DebtTypeConverters
```
Room 3 `ColumnTypeConverter`s for the debts tables (F4). `DebtKind` persists as its enum `name` (TEXT). Adding an enum entry is forward-compatible; a rename needs a data migration.

### `core/database/src/commonMain/kotlin/kpt/core/database/debts/dao/DebtDao.kt`

```kotlin
interface DebtDao
```
Room DAO for debts (F4). Reactive list + single reads; upsert + delete writes.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/debts/impl/DebtRepositoryImpl.kt:51</code></summary>

```kotlin
    @FromStore(AppStoreIds.DebtPaymentsMutable)
    private val paymentsWriteStore: MutableStore<String, DebtPayment>,
    private val debtDao: DebtDao,
    private val paymentDao: DebtPaymentDao,
    private val accountRepository: AccountRepository,
) : DebtRepository {
```

</details>

- `fun observeAll(): Flow<List<DebtEntity>>` — All debts, newest first (the list reorders by strategy in-domain).
- `fun observeById(id: String): Flow<DebtEntity?>` — One debt by id, reactive; null when absent/deleted.
- `suspend fun getById(id: String): DebtEntity?` — One debt by id, one-shot (form hydrate + payment balance read).
- `fun observeTotalOwed(): Flow<Double>` — Total owed across all debts (the list hero).
- `suspend fun upsert(debt: DebtEntity)` — Insert or replace a debt.
- `suspend fun deleteById(id: String)` — Delete a debt by id.
- `suspend fun clear()` — Wipe all debts (logout / cache clear).

### `core/database/src/commonMain/kotlin/kpt/core/database/debts/dao/DebtPaymentDao.kt`

```kotlin
interface DebtPaymentDao
```
Room DAO for debt payments (F4). Per-debt history + append-only inserts.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/debts/impl/DebtRepositoryImpl.kt:52</code></summary>

```kotlin
    private val paymentsWriteStore: MutableStore<String, DebtPayment>,
    private val debtDao: DebtDao,
    private val paymentDao: DebtPaymentDao,
    private val accountRepository: AccountRepository,
) : DebtRepository {

    override fun debts(scope: CoroutineScope): ScreenDataStream<List<Debt>> = debtsStore.asScreenStream(
```

</details>

- `fun observeForDebt(debtId: String): Flow<List<DebtPaymentEntity>>` — Payments for one debt, newest first.
- `fun observeAll(): Flow<List<DebtPaymentEntity>>` — All payments, newest first (for the write store's reader contract).
- `suspend fun insert(payment: DebtPaymentEntity)` — Insert a payment.
- `suspend fun deleteForDebt(debtId: String)` — Delete all payments for a debt (when the debt is deleted).
- `suspend fun clearAccountLink(accountId: String)` — Null out a deleted account's link on payments (keeps history, drops the seam).
- `suspend fun clear()` — Wipe all payments (logout / cache clear).

### `core/database/src/commonMain/kotlin/kpt/core/database/debts/entity/DebtEntity.kt`

```kotlin
data class DebtEntity(
```
Persistent row for a debt (F4). Stored locally only. Mirrors `kpt.core.model.debts.Debt`; mapping lives in `core/store/debts/`. `kind` uses the `kpt.core.database.debts.converter.DebtTypeConverters`.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/debts/dao/DebtDao.kt:25</code></summary>

```kotlin
    /** All debts, newest first (the list reorders by strategy in-domain). */
    @Query("SELECT * FROM money_debts ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<DebtEntity>>

    /** One debt by id, reactive; null when absent/deleted. */
    @Query("SELECT * FROM money_debts WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<DebtEntity?>
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/debts/entity/DebtPaymentEntity.kt`

```kotlin
data class DebtPaymentEntity(
```
Persistent row for one payment toward a debt (F4). Stored locally only. Mirrors `kpt.core.model.debts.DebtPayment`. The `debtId` index keeps the per-debt history read fast.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/debts/dao/DebtPaymentDao.kt:25</code></summary>

```kotlin
    /** Payments for one debt, newest first. */
    @Query("SELECT * FROM money_debt_payments WHERE debtId = :debtId ORDER BY paidAtMs DESC")
    fun observeForDebt(debtId: String): Flow<List<DebtPaymentEntity>>

    /** All payments, newest first (for the write store's reader contract). */
    @Query("SELECT * FROM money_debt_payments ORDER BY paidAtMs DESC")
    fun observeAll(): Flow<List<DebtPaymentEntity>>
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/di/DatabaseModule.kt`

```kotlin
val DatabaseModule = module
```
Koin module that provides the `AppDatabase` instance and the framework-infra DAO singletons.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/di/RepositoryModule.kt:41</code></summary>

```kotlin
 */
val DataModule = module {
    includes(platformModule, CommonModule, DatabaseModule, DatastoreModule, NetworkModule)

    // Every repository's Koin binding, GENERATED from `@RepositoryBinding` on the implementation.
    // Emitted into this same package, so this file needs no import and keeps its zero-demo-reference
    // property — which is what lets a template sync blind-copy it. A stripped fork simply generates
```

</details>

```kotlin
expect val platformModule: Module
```
Platform-specific Koin module that provides the `AppDatabase` singleton.

### `core/database/src/commonMain/kotlin/kpt/core/database/di/ForkDatabaseModule.kt`

```kotlin
val ForkDatabaseModule = module
```
THE FORK'S database DI seam. Empty on the neutral template — this is yours to fill.

<details><summary>Example</summary>

```kotlin
single { MyBackupScheduler(get<AppDatabase>()) }
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/document/dao/DocumentContentDao.kt`

```kotlin
interface DocumentContentDao
```
Room queries for document content rows.

<details><summary>Used in the template — <code>core/store/src/commonMain/kotlin/kpt/core/store/document/DocumentStore.kt:104</code></summary>

```kotlin
fun provideDocumentContentStore(
    service: DocumentApi,
    dao: DocumentContentDao,
): Store<DocumentContentKey, ByteArray> = StoreFactory.createStore(
    fetcher = Fetcher.of { key: DocumentContentKey ->
        service.downloadDocument(key.entityType, key.entityId, key.documentId).readRawBytes()
    },
```

</details>

- `fun observe(entityType: String, entityId: Int, documentId: Int): Flow<DocumentContentEntity?>` — Observes the cached content of one document.
- `suspend fun upsert(content: DocumentContentEntity)` — Inserts `content`, or replaces the row with the same key.
- `suspend fun delete(entityType: String, entityId: Int, documentId: Int)` — Deletes the cached content of one document.
- `suspend fun deleteAll()` — Deletes every `document_contents` row.

### `core/database/src/commonMain/kotlin/kpt/core/database/document/dao/DocumentDao.kt`

```kotlin
interface DocumentDao
```
Room queries for document rows.

<details><summary>Used in the template — <code>core/store/src/commonMain/kotlin/kpt/core/store/document/DocumentStore.kt:64</code></summary>

```kotlin
fun provideDocumentStore(
    service: DocumentApi,
    dao: DocumentDao,
): Store<DocumentKey, List<Document>> = StoreFactory.createStore(
    fetcher = Fetcher.of { key: DocumentKey -> service.getDocuments(key.entityType, key.entityId) },
    sourceOfTruth = SourceOfTruth.of(
        // An empty table reads as an empty LIST, never as null. A reader that maps "no rows" to null
```

</details>

- `fun observeForEntity(entityType: String, entityId: Int): Flow<List<DocumentEntity>>` — Observe the documents attached to one resource — the scoping every read uses.
- `fun observeById(id: Int): Flow<DocumentEntity?>` — Observes the `documents` row whose `id` is `id`.
- `suspend fun getById(id: Int): DocumentEntity?` — Reads the `documents` row whose `id` is `id`.
- `suspend fun upsertAll(documents: List<DocumentEntity>)` — Inserts `documents`, or replaces rows with the same key.
- `suspend fun deleteById(id: Int)` — Deletes the `documents` rows whose `id` is `id`.
- `suspend fun deleteForEntity(entityType: String, entityId: Int)` — Deletes the `documents` rows whose `parentEntityType` is `entityType` and `parentEntityId` is `entityId`.
- `suspend fun deleteAll()` — Deletes every `documents` row.
- `suspend fun replaceForEntity(entityType: String, entityId: Int, documents: List<DocumentEntity>)` — Make the entity's rows EXACTLY the server's list. The store's writer used `upsertAll` alone, so a document deleted on the server (or through this app) stayed in the table forever and kept showing in the list after its own delete.

### `core/database/src/commonMain/kotlin/kpt/core/database/document/entity/DocumentContentEntity.kt`

```kotlin
class DocumentContentEntity(
```
One document's FILE — the bytes behind a `DocumentEntity` row — as the local source of truth for the `documentContent` store.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/document/dao/DocumentContentDao.kt:29</code></summary>

```kotlin
            "AND documentId = :documentId LIMIT 1",
    )
    fun observe(entityType: String, entityId: Int, documentId: Int): Flow<DocumentContentEntity?>

    /** Inserts `content`, or replaces the row with the same key. */
    @Upsert
    suspend fun upsert(content: DocumentContentEntity)
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/document/entity/DocumentEntity.kt`

```kotlin
data class DocumentEntity(
```
Document METADATA attached to a Fineract resource (client, loan, group…).

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/document/dao/DocumentDao.kt:29</code></summary>

```kotlin
        "SELECT * FROM documents WHERE parentEntityType = :entityType AND parentEntityId = :entityId ORDER BY name ASC",
    )
    fun observeForEntity(entityType: String, entityId: Int): Flow<List<DocumentEntity>>

    /** Observes the `documents` row whose `id` is `id`. */
    @Query("SELECT * FROM documents WHERE id = :id LIMIT 1")
    fun observeById(id: Int): Flow<DocumentEntity?>
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/document/mapper/DocumentMapper.kt`

```kotlin
fun DocumentEntity.toDomain(): Document = Document(
```
Maps the stored row to its domain model.

```kotlin
fun Document.toEntity(parentEntityType: String, parentEntityId: Int): DocumentEntity = DocumentEntity(
```
`parentEntityType` / `parentEntityId` come from the REQUEST, not the response — Fineract's document payload does not echo the owner back, and they are the index this table is read by.

### `core/database/src/commonMain/kotlin/kpt/core/database/goals/dao/GoalContributionDao.kt`

```kotlin
interface GoalContributionDao
```
Room DAO for goal contributions (F3). The per-goal history + the summed-saved projections are reactive so the goals list, detail progress and total-saved hero all stay live as contributions land.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/goals/impl/GoalRepositoryImpl.kt:52</code></summary>

```kotlin
    private val contributionsWriteStore: MutableStore<String, GoalContribution>,
    private val goalDao: GoalDao,
    private val contributionDao: GoalContributionDao,
    private val accountRepository: AccountRepository,
) : GoalRepository {

    override fun goals(scope: CoroutineScope): ScreenDataStream<List<Goal>> = goalsStore.asScreenStream(
```

</details>

- `fun observeForGoal(goalId: String): Flow<List<GoalContributionEntity>>` — Contributions for one goal, newest first.
- `fun observeAll(): Flow<List<GoalContributionEntity>>` — All contributions, newest first (used to fold per-goal saved totals for the list).
- `fun observeSavedForGoal(goalId: String): Flow<Double>` — Summed saved for one goal (0 when none).
- `fun observeTotalSaved(): Flow<Double>` — Summed saved across every goal (the total-saved hero).
- `suspend fun insert(contribution: GoalContributionEntity)` — Insert a contribution.
- `suspend fun deleteForGoal(goalId: String)` — Delete all contributions for a goal (when the goal is deleted).
- `suspend fun clearAccountLink(accountId: String)` — Null out a deleted account's link on contributions (keeps history, drops the seam).
- `suspend fun clear()` — Wipe all contributions (logout / cache clear).

### `core/database/src/commonMain/kotlin/kpt/core/database/goals/dao/GoalDao.kt`

```kotlin
interface GoalDao
```
Room DAO for savings goals (F3). Reactive reads back the goals list + a single goal; writes are upsert + delete. The reactive queries feed the Store5 OFFLINE_LOCAL_ONLY `GoalsStore`.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/goals/impl/GoalRepositoryImpl.kt:51</code></summary>

```kotlin
    @FromStore(AppStoreIds.GoalContributionsMutable)
    private val contributionsWriteStore: MutableStore<String, GoalContribution>,
    private val goalDao: GoalDao,
    private val contributionDao: GoalContributionDao,
    private val accountRepository: AccountRepository,
) : GoalRepository {
```

</details>

- `fun observeAll(): Flow<List<GoalEntity>>` — All goals, newest first.
- `fun observeById(id: String): Flow<GoalEntity?>` — One goal by id, reactive; null when absent (deleted).
- `suspend fun getById(id: String): GoalEntity?` — One goal by id, one-shot (form hydrate).
- `suspend fun upsert(goal: GoalEntity)` — Insert or replace a goal.
- `suspend fun deleteById(id: String)` — Delete a goal by id.
- `suspend fun clear()` — Wipe all goals (logout / cache clear).

### `core/database/src/commonMain/kotlin/kpt/core/database/goals/entity/GoalContributionEntity.kt`

```kotlin
data class GoalContributionEntity(
```
Persistent row for one contribution toward a goal (F3). Stored locally only. Mirrors `kpt.core.model.goals.GoalContribution`. The `goalId` index keeps the per-goal sum + history reads fast.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/goals/dao/GoalContributionDao.kt:29</code></summary>

```kotlin
    /** Contributions for one goal, newest first. */
    @Query("SELECT * FROM money_goal_contributions WHERE goalId = :goalId ORDER BY contributedAtMs DESC")
    fun observeForGoal(goalId: String): Flow<List<GoalContributionEntity>>

    /** All contributions, newest first (used to fold per-goal saved totals for the list). */
    @Query("SELECT * FROM money_goal_contributions ORDER BY contributedAtMs DESC")
    fun observeAll(): Flow<List<GoalContributionEntity>>
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/goals/entity/GoalEntity.kt`

```kotlin
data class GoalEntity(
```
Persistent row for a savings goal (F3). Stored locally only. Mirrors `kpt.core.model.goals.Goal`; mapping lives in `core/store/goals/`. All primitives — no converter.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/goals/dao/GoalDao.kt:28</code></summary>

```kotlin
    /** All goals, newest first. */
    @Query("SELECT * FROM money_goals ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<GoalEntity>>

    /** One goal by id, reactive; null when absent (deleted). */
    @Query("SELECT * FROM money_goals WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<GoalEntity?>
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/group/converter/GroupTypeConverters.kt`

```kotlin
class GroupTypeConverters
```
Created by Pronay Sarker on 17/02/2025 (7:45 AM)

### `core/database/src/commonMain/kotlin/kpt/core/database/group/dao/GroupPayloadDao.kt`

```kotlin
interface GroupPayloadDao
```
Offline group payload queue.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/group/dao/GroupsDao.kt:32</code></summary>

```kotlin
@Dao
interface GroupsDao :
    GroupPayloadDao {
    /** Saves `group`, replacing any row with the same key. */
    @Insert(entity = GroupEntity::class, onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGroup(group: GroupEntity)
```

</details>

- `suspend fun insertGroupPayload(groupPayload: GroupPayloadEntity)` — Saves `groupPayload`, replacing any row with the same key.
- `suspend fun updateGroupPayload(payload: GroupPayloadEntity)` — Updates the stored row of `payload`.
- `suspend fun deleteGroupPayloadById(groupId: Int)` — Deletes the `GroupPayload` rows whose `id` is `groupId`.
- `fun getAllGroupPayloads(): Flow<List<GroupPayloadEntity>>` — Observes the `GroupPayload` rows.
- `fun observeGroupPayload(id: Int): Flow<GroupPayloadEntity?>` — One queued offline group, for the write store's source of truth.
- `suspend fun deleteAllGroupPayloads()` — The logout purge for the offline group queue.

### `core/database/src/commonMain/kotlin/kpt/core/database/group/dao/GroupsDao.kt`

```kotlin
interface GroupsDao :
```
Created by Pronay Sarker on 15/02/2025 (1:07 PM)

<details><summary>Used in the template — <code>core/store/src/commonMain/kotlin/kpt/core/store/group/GroupStore.kt:44</code></summary>

```kotlin
fun provideGroupStore(
    service: GroupApi,
    dao: GroupsDao,
): Store<OwnerScope, List<Group>> = StoreFactory.createStore(
    // Walks EVERY page, not just the first — a single `limit = 100` call hid every group past the first
    // hundred. The directory needs the whole list for the A–Z rail and a complete offline cache.
    fetcher = Fetcher.of { _: OwnerScope ->
```

</details>

- `suspend fun insertGroup(group: GroupEntity)` — Saves `group`, replacing any row with the same key.
- `suspend fun insertLoanAccount(loanAccount: LoanAccountEntity)` — Saves `loanAccount`, replacing any row with the same key.
- `suspend fun insertSavingsAccount(savingsAccount: SavingsAccountEntity)` — Saves `savingsAccount`, replacing any row with the same key.
- `fun getAllGroups(): Flow<List<GroupEntity>>` — Observes the `GroupTable` rows.
- `fun getGroupsByOwner(ownerId: Int): Flow<List<GroupEntity>>` — Observes the `GroupTable` rows owned by `ownerId` — the signed-in officer's roster scope. Read by the owner-scoped `groups` store (`@StoreProvider(scope = Owner)`).
- `suspend fun getAllGroups(offset: Int, limit: Int): List<GroupEntity>` — Reads one page of groups.
- `fun getGroupById(groupId: Int): Flow<GroupEntity>` — Observes the `GroupTable` row whose `id` is `groupId`.
- `fun getLoanAccountsByGroupId(groupId: Int): Flow<List<LoanAccountEntity>>` — Observes the `LoanAccountEntity` rows whose `groupId` is `groupId`.
- `fun getSavingsAccountsByGroupId(groupId: Int): Flow<List<SavingsAccountEntity>>` — Observes the `SavingsAccount` rows whose `groupId` is `groupId`.
- `suspend fun saveGroupWithDate(group: GroupEntity)` — Persist a group, deriving its split date columns. Was `GroupsDaoHelper.saveGroup`.
- `val id = group.id`
- `val date = if (group.activationDate.size >= 3 && id != null)`
- `fun observeGroupWithDate(groupId: Int): Flow<GroupEntity> =` — Read a group back with `activationDate` rebuilt from its columns — the inverse of `saveGroupWithDate`, so a stored group round-trips. Was `GroupsDaoHelper.getGroup`.
- `suspend fun saveGroupAccounts(groupAccounts: GroupAccounts, groupId: Int)` — Was `GroupsDaoHelper.saveGroupAccounts` — now atomic across both tables.
  _…more members; read the file._

### `core/database/src/commonMain/kotlin/kpt/core/database/group/entity/GroupAccounts.kt`

```kotlin
data class GroupAccounts(
```
The loan and savings accounts of a group.

<details><summary>Used in the template — <code>feature/center/src/commonTest/kotlin/kpt/feature/center/testing/FakeCenterRepositories.kt:92</code></summary>

```kotlin
    /** Members / accounts — Loading until a test sets them. */
    val membersState = MutableStateFlow<ScreenState<GroupWithAssociations>>(ScreenState.Loading)
    val accountsState = MutableStateFlow<ScreenState<GroupAccounts>>(ScreenState.Loading)

    override fun groupWithMembersStream(groupId: Int, scope: CoroutineScope): ScreenDataStream<GroupWithAssociations> =
        screenDataStreamForTesting(membersState)
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/group/entity/GroupDateEntity.kt`

```kotlin
data class GroupDateEntity(
```
Room row for a group date.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/group/converter/GroupTypeConverters.kt:28</code></summary>

```kotlin
    /** Stores a `GroupDateEntity?` in a JSON column. */
    @ColumnTypeConverter
    fun fromGroupDate(date: GroupDateEntity?): String? {
        return date?.let { Json.encodeToString(it) }
    }

    /** Reads a `GroupDateEntity?` back from the JSON column it is stored in. */
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/group/entity/GroupEntity.kt`

```kotlin
data class GroupEntity(
```
Room row for a group.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/center/dao/CenterDao.kt:83</code></summary>

```kotlin
    /** Observes the `GroupTable` rows whose `centerId` is `centerId`. */
    @Query("SELECT * FROM GroupTable WHERE centerId = :centerId")
    fun getCenterAssociateGroups(centerId: Int): Flow<List<GroupEntity>>

    /**
     * Persist a center, deriving its split date columns from `activationDate`.
     *
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/group/entity/GroupPayloadEntity.kt`

```kotlin
data class GroupPayloadEntity(
```
Room row for a group payload.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/group/dao/GroupPayloadDao.kt:22</code></summary>

```kotlin
interface GroupPayloadDao {
    /** Saves `groupPayload`, replacing any row with the same key. */
    @Insert(entity = GroupPayloadEntity::class, onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGroupPayload(groupPayload: GroupPayloadEntity)

    /** Updates the stored row of `payload`. */
    @Update(entity = GroupPayloadEntity::class, onConflict = OnConflictStrategy.NONE)
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/group/entity/GroupWithAssociations.kt`

```kotlin
data class GroupWithAssociations(
```
Created by ishankhanna on 29/06/14.

<details><summary>Used in the template — <code>feature/center/src/commonTest/kotlin/kpt/feature/center/testing/FakeCenterRepositories.kt:91</code></summary>

```kotlin

    /** Members / accounts — Loading until a test sets them. */
    val membersState = MutableStateFlow<ScreenState<GroupWithAssociations>>(ScreenState.Loading)
    val accountsState = MutableStateFlow<ScreenState<GroupAccounts>>(ScreenState.Loading)

    override fun groupWithMembersStream(groupId: Int, scope: CoroutineScope): ScreenDataStream<GroupWithAssociations> =
        screenDataStreamForTesting(membersState)
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/household/converter/HouseholdTypeConverters.kt`

```kotlin
class HouseholdTypeConverters
```
Room 3 `ColumnTypeConverter`s for the household tables (F8). `MemberRole`, `SplitKind` and `SyncState` each persist as their enum `name` (TEXT). Adding an entry is forward-compatible; a rename needs a data migration.

### `core/database/src/commonMain/kotlin/kpt/core/database/household/dao/HouseholdDao.kt`

```kotlin
interface HouseholdDao
```
Room DAO for the single local household (F8). The demo seeds at most one.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/household/impl/HouseholdRepositoryImpl.kt:76</code></summary>

```kotlin
    @FromStore(AppStoreIds.HouseholdMembersMutable) private val memberWriteStore: MutableStore<String, HouseholdMember>,
    @FromStore(AppStoreIds.SharedExpensesMutable) private val expenseWriteStore: MutableStore<String, SharedExpense>,
    private val householdDao: HouseholdDao,
    private val expenseDao: SharedExpenseDao,
    private val remote: HouseholdSyncRemote,
) : HouseholdRepository {
```

</details>

- `fun observeCurrent(): Flow<HouseholdEntity?>` — The current household, reactive; null until one is created/joined.
- `suspend fun getCurrent(): HouseholdEntity?` — The current household, one-shot.
- `suspend fun upsert(household: HouseholdEntity)` — Insert or replace the household.
- `suspend fun setCloudSync(id: String, enabled: Boolean)` — Toggle cloud sync for a household.
- `suspend fun clear()` — Wipe (logout / cache clear).

### `core/database/src/commonMain/kotlin/kpt/core/database/household/dao/HouseholdMemberDao.kt`

```kotlin
interface HouseholdMemberDao
```
Room DAO for household members (F8).

<details><summary>Used in the template — <code>core/store/src/commonMain/kotlin/kpt/core/store/household/impl/HouseholdStore.kt:45</code></summary>

```kotlin
@StoreProvider(id = "householdMembers")
@CacheKey(fn = "forHousehold", key = "householdMembers:{householdId}", params = ["householdId:String"])
fun provideHouseholdMembersStore(dao: HouseholdMemberDao): Store<String, List<HouseholdMember>> =
    StoreFactory.createOfflineStore(
        sourceOfTruth = SourceOfTruth.of(
            reader = { householdId: String ->
                dao.observeByHousehold(householdId).map { rows -> rows.map { it.toDomain() } }
```

</details>

- `fun observeByHousehold(householdId: String): Flow<List<HouseholdMemberEntity>>` — Members of a household, join order.
- `fun observeById(id: String): Flow<HouseholdMemberEntity?>` — One member by id, reactive; null when absent.
- `suspend fun upsert(member: HouseholdMemberEntity)` — Insert or replace a member.
- `suspend fun deleteById(id: String)` — Remove a member.
- `suspend fun clear()` — Wipe (logout / cache clear).

### `core/database/src/commonMain/kotlin/kpt/core/database/household/dao/SharedExpenseDao.kt`

```kotlin
interface SharedExpenseDao
```
Room DAO for shared expenses (F8) — the MUTABLE write store's source of truth.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/household/impl/HouseholdRepositoryImpl.kt:77</code></summary>

```kotlin
    @FromStore(AppStoreIds.SharedExpensesMutable) private val expenseWriteStore: MutableStore<String, SharedExpense>,
    private val householdDao: HouseholdDao,
    private val expenseDao: SharedExpenseDao,
    private val remote: HouseholdSyncRemote,
) : HouseholdRepository {

    private val conflictResolver = SharedExpenseConflictResolver()
```

</details>

- `fun observeByHousehold(householdId: String): Flow<List<SharedExpenseEntity>>` — A household's expenses, newest first (the activity list).
- `fun observeById(id: String): Flow<SharedExpenseEntity?>` — One expense by id, reactive; null when absent.
- `suspend fun getById(id: String): SharedExpenseEntity?` — One expense by id, one-shot (sync replay rebuilds the payload from here).
- `suspend fun getExpenses(householdId: String): List<SharedExpenseEntity>` — A household's expenses, one-shot (the sync drain + cloud-toggle backlog).
- `suspend fun upsert(expense: SharedExpenseEntity)` — Insert or replace an expense.
- `suspend fun setSyncState(id: String, syncState: String)` — Update just the sync state (after a mirror lands, fails, or conflicts).
- `suspend fun deleteById(id: String)` — Delete an expense by id.
- `suspend fun clear()` — Wipe (logout / cache clear).

### `core/database/src/commonMain/kotlin/kpt/core/database/household/entity/HouseholdEntity.kt`

```kotlin
data class HouseholdEntity(
```
Persistent row for a shared household (F8). Stored locally; cloud sync (when enabled) mirrors the shared-expense writes, not this record. Mirrors `kpt.core.model.household.Household`.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/household/dao/HouseholdDao.kt:25</code></summary>

```kotlin
    /** The current household, reactive; null until one is created/joined. */
    @Query("SELECT * FROM money_households ORDER BY createdAtMs ASC LIMIT 1")
    fun observeCurrent(): Flow<HouseholdEntity?>

    /** The current household, one-shot. */
    @Query("SELECT * FROM money_households ORDER BY createdAtMs ASC LIMIT 1")
    suspend fun getCurrent(): HouseholdEntity?
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/household/entity/HouseholdMemberEntity.kt`

```kotlin
data class HouseholdMemberEntity(
```
Persistent row for a household member (F8). Stored locally. `role` uses the `kpt.core.database.household.converter.HouseholdTypeConverters`. Mirrors `kpt.core.model.household.HouseholdMember`.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/household/dao/HouseholdMemberDao.kt:25</code></summary>

```kotlin
    /** Members of a household, join order. */
    @Query("SELECT * FROM money_household_members WHERE householdId = :householdId ORDER BY joinedAtMs ASC")
    fun observeByHousehold(householdId: String): Flow<List<HouseholdMemberEntity>>

    /** One member by id, reactive; null when absent. */
    @Query("SELECT * FROM money_household_members WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<HouseholdMemberEntity?>
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/household/entity/SharedExpenseEntity.kt`

```kotlin
data class SharedExpenseEntity(
```
Persistent row for a shared expense (F8) — the MUTABLE write-sync archetype's local source of truth. The write store commits here first, then mirrors to the demo remote; `syncState` records whether that mirror landed.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/household/dao/SharedExpenseDao.kt:25</code></summary>

```kotlin
    /** A household's expenses, newest first (the activity list). */
    @Query("SELECT * FROM money_shared_expenses WHERE householdId = :householdId ORDER BY occurredAtMs DESC")
    fun observeByHousehold(householdId: String): Flow<List<SharedExpenseEntity>>

    /** One expense by id, reactive; null when absent. */
    @Query("SELECT * FROM money_shared_expenses WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<SharedExpenseEntity?>
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/investments/dao/HoldingDao.kt`

```kotlin
interface HoldingDao
```
Room DAO for portfolio holdings (F6). Reactive list + single reads; upsert + delete writes.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/investments/impl/HoldingRepositoryImpl.kt:48</code></summary>

```kotlin
    private val watchSymbolsWriteStore: MutableStore<String, WatchSymbol>,
    @FromStore(AppStoreIds.Prices) private val pricesStore: Store<String, List<Quote>>,
    private val holdingDao: HoldingDao,
    private val watchSymbolDao: WatchSymbolDao,
) : HoldingRepository {

    override fun holdings(scope: CoroutineScope): ScreenDataStream<List<Holding>> =
```

</details>

- `fun observeAll(): Flow<List<HoldingEntity>>` — All holdings, newest first.
- `fun observeById(id: String): Flow<HoldingEntity?>` — One holding by id, reactive; null when absent/deleted.
- `suspend fun getById(id: String): HoldingEntity?` — One holding by id, one-shot (form hydrate).
- `suspend fun upsert(holding: HoldingEntity)` — Insert or replace a holding.
- `suspend fun deleteById(id: String)` — Delete a holding by id.
- `suspend fun clear()` — Wipe all holdings (logout / cache clear).

### `core/database/src/commonMain/kotlin/kpt/core/database/investments/dao/QuoteDao.kt`

```kotlin
interface QuoteDao
```
Room DAO for the cached price feed (F6) — the NETWORK_WITH_CACHE source-of-truth.

<details><summary>Used in the template — <code>core/store/src/commonMain/kotlin/kpt/core/store/investments/impl/PricesStore.kt:44</code></summary>

```kotlin
    api: CoinGeckoApi,
    networkMonitor: NetworkMonitor,
    dao: QuoteDao,
): Store<String, List<Quote>> {
    val validator = DefaultValidator.withTtl<List<Quote>>(AppStoreRegistry.Ttl.PRICES)
    return StoreFactory.createStore(
        fetcher = Fetcher.of { symbols: String ->
```

</details>

- `fun observeForSymbols(symbols: List<String>): Flow<List<QuoteEntity>>` — Cached quotes for a set of symbols, reactive.
- `suspend fun upsertAll(quotes: List<QuoteEntity>)` — Insert or replace a batch of quotes (one atomic cache write).
- `suspend fun clear()` — Wipe all cached quotes (logout / cache clear).

### `core/database/src/commonMain/kotlin/kpt/core/database/investments/dao/WatchSymbolDao.kt`

```kotlin
interface WatchSymbolDao
```
Room DAO for watchlist symbols (F6). Reactive list; upsert + delete writes.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/investments/impl/HoldingRepositoryImpl.kt:49</code></summary>

```kotlin
    @FromStore(AppStoreIds.Prices) private val pricesStore: Store<String, List<Quote>>,
    private val holdingDao: HoldingDao,
    private val watchSymbolDao: WatchSymbolDao,
) : HoldingRepository {

    override fun holdings(scope: CoroutineScope): ScreenDataStream<List<Holding>> =
        holdingsStore.asScreenStream(
```

</details>

- `fun observeAll(): Flow<List<WatchSymbolEntity>>` — All watched symbols, newest first.
- `suspend fun getAll(): List<WatchSymbolEntity>` — All watched symbols, one-shot (symbol-set read for the price fetch).
- `suspend fun upsert(symbol: WatchSymbolEntity)` — Insert or replace a watched symbol.
- `suspend fun deleteById(id: String)` — Remove a watched symbol by id.
- `suspend fun clear()` — Wipe the watchlist (logout / cache clear).

### `core/database/src/commonMain/kotlin/kpt/core/database/investments/entity/HoldingEntity.kt`

```kotlin
data class HoldingEntity(
```
Persistent row for a portfolio holding (F6). Stored locally only; the live price joins in-domain from the networked quote feed. Mirrors `kpt.core.model.investments.Holding`.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/investments/dao/HoldingDao.kt:25</code></summary>

```kotlin
    /** All holdings, newest first. */
    @Query("SELECT * FROM money_holdings ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<HoldingEntity>>

    /** One holding by id, reactive; null when absent/deleted. */
    @Query("SELECT * FROM money_holdings WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<HoldingEntity?>
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/investments/entity/QuoteEntity.kt`

```kotlin
data class QuoteEntity(
```
Cached quote for one symbol (F6) — the source-of-truth for the NETWORK_WITH_CACHE price feed, so the portfolio shows last-known prices offline. Keyed by `symbol`. Mirrors `kpt.core.model.investments.Quote`.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/investments/dao/QuoteDao.kt:25</code></summary>

```kotlin
    /** Cached quotes for a set of symbols, reactive. */
    @Query("SELECT * FROM money_quotes WHERE symbol IN (:symbols)")
    fun observeForSymbols(symbols: List<String>): Flow<List<QuoteEntity>>

    /** Insert or replace a batch of quotes (one atomic cache write). */
    @Upsert
    suspend fun upsertAll(quotes: List<QuoteEntity>)
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/investments/entity/WatchSymbolEntity.kt`

```kotlin
data class WatchSymbolEntity(
```
Persistent row for a watchlist symbol (F6) — a tracked symbol with no position. Local only. Mirrors `kpt.core.model.investments.WatchSymbol`.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/investments/dao/WatchSymbolDao.kt:25</code></summary>

```kotlin
    /** All watched symbols, newest first. */
    @Query("SELECT * FROM money_watch_symbols ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<WatchSymbolEntity>>

    /** All watched symbols, one-shot (symbol-set read for the price fetch). */
    @Query("SELECT * FROM money_watch_symbols")
    suspend fun getAll(): List<WatchSymbolEntity>
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/ledger/converter/LedgerTypeConverters.kt`

```kotlin
class LedgerTypeConverters
```
Room 3 `ColumnTypeConverter`s for the ledger-domain tables (`money_transactions`, `money_budgets`).

### `core/database/src/commonMain/kotlin/kpt/core/database/ledger/dao/BudgetDao.kt`

```kotlin
interface BudgetDao
```
Data-access object for the `money_budgets` table (F2 budgets). Reads are reactive `Flow`s scoped to a month; writes are `suspend`.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/ledger/impl/BudgetRepositoryImpl.kt:52</code></summary>

```kotlin
    @FromStore(AppStoreIds.Budgets) private val budgetsStore: Store<String, List<Budget>>,
    @FromStore(AppStoreIds.BudgetsMutable) private val budgetsWriteStore: MutableStore<String, Budget>,
    private val budgetDao: BudgetDao,
    private val transactionDao: TransactionDao,
) : BudgetRepository {

    override fun budgetsForMonth(yearMonth: String, scope: CoroutineScope): ScreenDataStream<List<Budget>> =
```

</details>

- `fun observeForMonth(yearMonth: String): Flow<List<BudgetEntity>>` — Observe a month's budgets. Emits on every change.
- `fun observeById(id: String): Flow<BudgetEntity?>` — Observe a single budget by `id`. Emits `null` if it has been deleted. Backs the write store.
- `suspend fun getByCategoryMonth(category: TransactionCategory, yearMonth: String): BudgetEntity?` — One-shot read of the budget for a category + month, or null — used to overwrite in place.
- `suspend fun upsert(entity: BudgetEntity)` — Insert-or-replace. The `id` is the primary key, so re-saving overwrites.
- `suspend fun deleteById(id: String)` — Remove a budget by `id`. No-op if absent.
- `suspend fun deleteAll()` — Clears every row. Called on logout via `StoreCacheManager.clearAll()` and the store's `deleteAll`.

### `core/database/src/commonMain/kotlin/kpt/core/database/ledger/dao/TransactionDao.kt`

```kotlin
interface TransactionDao
```
Data-access object for the `money_transactions` table (F2).

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/ledger/impl/BudgetRepositoryImpl.kt:53</code></summary>

```kotlin
    @FromStore(AppStoreIds.BudgetsMutable) private val budgetsWriteStore: MutableStore<String, Budget>,
    private val budgetDao: BudgetDao,
    private val transactionDao: TransactionDao,
) : BudgetRepository {

    override fun budgetsForMonth(yearMonth: String, scope: CoroutineScope): ScreenDataStream<List<Budget>> =
        budgetsStore.asScreenStream(
```

</details>

- `fun observeForMonth(yearMonth: String): Flow<List<TransactionEntity>>` — Observe a month's transactions, newest first. Emits on every change.
- `fun observeById(id: String): Flow<TransactionEntity?>` — Observe a single transaction by `id`. Emits `null` if it has been deleted.
- `suspend fun getById(id: String): TransactionEntity?` — One-shot read for non-reactive callers (mappers, tests).
- `fun observeMonthIncome(yearMonth: String): Flow<Double>` — Reactive sum of INCOME amounts in the month.
- `fun observeMonthExpense(yearMonth: String): Flow<Double>` — Reactive sum of EXPENSE amounts in the month.
- `fun observeCategorySpend(yearMonth: String): Flow<List<CategorySpendRow>>` — Reactive per-category EXPENSE spend for the month — the group-by aggregation that the budgets screen joins against each category's limit. Categories with no spend simply do not appear.
- `suspend fun upsert(entity: TransactionEntity)` — Insert-or-replace. The `id` is the primary key, so re-saving overwrites.
- `suspend fun deleteById(id: String)` — Remove a transaction by `id`. No-op if absent.
- `suspend fun clearAccountLink(accountId: String)` — Drop the account link on every transaction that referenced a now-deleted F1 account — the transaction history is kept, only the dangling `TransactionEntity.accountId` is nulled.
- `suspend fun deleteAll()` — Clears every row. Called on logout via `StoreCacheManager.clearAll()` and the store's `deleteAll`.

```kotlin
data class CategorySpendRow(
```
Projection row for `TransactionDao.observeCategorySpend` — one category and its summed expense for the month. The `category` column is read through the ledger converter.

### `core/database/src/commonMain/kotlin/kpt/core/database/ledger/entity/BudgetEntity.kt`

```kotlin
data class BudgetEntity(
```
Persistent row for a monthly per-category spend limit (F2 budgets). Stored locally only. Mirrors `kpt.core.model.ledger.Budget`; mapping lives in `core/store/ledger/`.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/ledger/dao/BudgetDao.kt:34</code></summary>

```kotlin
    /** Observe a month's budgets. Emits on every change. */
    @Query("SELECT * FROM money_budgets WHERE yearMonth = :yearMonth ORDER BY category ASC")
    fun observeForMonth(yearMonth: String): Flow<List<BudgetEntity>>

    /** Observe a single budget by [id]. Emits `null` if it has been deleted. Backs the write store. */
    @Query("SELECT * FROM money_budgets WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<BudgetEntity?>
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/ledger/entity/TransactionEntity.kt`

```kotlin
data class TransactionEntity(
```
Persistent row for one ledger transaction (F2 Transactions & budgets). Stored locally only. Mirrors `kpt.core.model.ledger.Transaction`; mapping lives in `core/store/ledger/`.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/ledger/dao/TransactionDao.kt:35</code></summary>

```kotlin
    /** Observe a month's transactions, newest first. Emits on every change. */
    @Query("SELECT * FROM money_transactions WHERE yearMonth = :yearMonth ORDER BY occurredAtMs DESC, createdAtMs DESC")
    fun observeForMonth(yearMonth: String): Flow<List<TransactionEntity>>

    /** Observe a single transaction by [id]. Emits `null` if it has been deleted. */
    @Query("SELECT * FROM money_transactions WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<TransactionEntity?>
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/loan/converter/LoanScheduleTypeConverters.kt`

```kotlin
class LoanScheduleTypeConverters
```
Room column converters for loan schedule fields.

### `core/database/src/commonMain/kotlin/kpt/core/database/loan/converter/LoanTermTypeConverters.kt`

```kotlin
class LoanTermTypeConverters
```
Room column converters for loan term fields.

### `core/database/src/commonMain/kotlin/kpt/core/database/loan/converter/LoanTypeConverters.kt`

```kotlin
class LoanTypeConverters
```
_No KDoc at source._

### `core/database/src/commonMain/kotlin/kpt/core/database/loan/dao/LoanDao.kt`

```kotlin
interface LoanDao :
```
Room queries for loan rows.

<details><summary>Used in the template — <code>core/store/src/commonMain/kotlin/kpt/core/store/loan/LoanStore.kt:44</code></summary>

```kotlin
fun provideLoanStore(
    service: LoanApi,
    dao: LoanDao,
    owner: CurrentOwner,
): Store<Int, LoanWithAssociations> = OwnerKeyedStore(
    owner = owner,
    byOwner = StoreFactory.createStore(
```

</details>

- `suspend fun saveLoanWithAssociations(loanWithAssociations: LoanWithAssociationsEntity)` — Saves `loanWithAssociations`, replacing any row with the same key.
- `fun getLoanById(loanId: Int): Flow<LoanWithAssociationsEntity?>` — Observes the `LoanWithAssociations` row whose `id` is `loanId`.
- `suspend fun deleteLoanById(loanId: Int)` — Per-key clear for the `loans` store (`Store.clear(loanId)`).
- `suspend fun deleteAllLoans()` — What the logout purge reaches through the `loans` store's `deleteAll`.
- `suspend fun saveLoanWithAssociationsShaped(loan: LoanWithAssociationsEntity)` — Persist a loan, stamping its id onto the summary and timeline rows and splitting the timeline's `actualDisbursementDate` into columns. Was `LoanDaoHelper.saveLoanById`.
- `fun observeLoanWithAssociationsShaped(loanId: Int): Flow<LoanWithAssociationsEntity?> =` — Read a loan back with `actualDisbursementDate` rebuilt — the inverse of `saveLoanWithAssociationsShaped`. Was `LoanDaoHelper.getLoanById`.

### `core/database/src/commonMain/kotlin/kpt/core/database/loan/dao/LoanRepaymentDao.kt`

```kotlin
interface LoanRepaymentDao
```
Repayment queue, repayment template and payment-type options.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/loan/dao/LoanDao.kt:27</code></summary>

```kotlin
@Dao
interface LoanDao :
    LoanRepaymentDao,
    LoanTemplateCacheDao {
    /** Saves `loanWithAssociations`, replacing any row with the same key. */
    @Insert(entity = LoanWithAssociationsEntity::class, onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveLoanWithAssociations(loanWithAssociations: LoanWithAssociationsEntity)
```

</details>

- `suspend fun insertLoanRepaymentTransaction(request: LoanRepaymentRequestEntity)` — Saves `request`, replacing any row with the same key.
- `suspend fun insertPaymentTypeOption(paymentTypeOption: PaymentTypeOptionEntity)` — Saves `paymentTypeOption`, replacing any row with the same key.
- `fun getPaymentTypeOptions(): Flow<List<PaymentTypeOptionEntity>>` — Observes the `PaymentTypeOption` rows.
- `suspend fun getLoanRepaymentRequest(loanId: Int): LoanRepaymentRequestEntity?` — Reads the `LoanRepaymentRequestEntity` row whose `loanId` is `loanId`.
- `suspend fun updateLoanRepaymentRequest(loanRepaymentRequest: LoanRepaymentRequestEntity)` — Updates the stored row of `loanRepaymentRequest`.
- `fun readAllLoanRepaymentTransaction(): Flow<List<LoanRepaymentRequestEntity>>` — Observes the `LoanRepaymentRequestEntity` rows, ordered by `timeStamp`.
- `suspend fun insertLoanRepaymentTemplate(template: LoanRepaymentTemplateEntity)` — Saves `template`, replacing any row with the same key.
- `suspend fun getLoanRepaymentTemplate(loanId: Int): LoanRepaymentTemplateEntity?` — Reads the `LoanRepaymentTemplate` row whose `loanId` is `loanId`.
- `suspend fun deleteLoanRepaymentByLoanId(loanId: Int)` — Deletes the `LoanRepaymentTemplate` rows whose `loanId` is `loanId`.
- `suspend fun deleteAllLoanRepaymentTemplates()` — Deletes every `LoanRepaymentTemplate` row.
- `suspend fun saveLoanRepaymentTransaction(loanId: Int, request: LoanRepaymentRequestEntity)` — Queue an offline repayment, stamping the loan and the submission time (seconds, which is what the sync payload expects). Was `LoanDaoHelper.saveLoanRepaymentTransaction`.
- `suspend fun saveLoanRepaymentTemplateFor(` — Persist a repayment template with its payment-type options. Was `LoanDaoHelper.saveLoanRepaymentTemplate` — now atomic, so the template cannot land without the options a repayment form needs to render.
- `val stamped = template.copy(loanId = loanId)`
- `fun observeLoanRepaymentTemplate(loanId: Int): Flow<LoanRepaymentTemplateEntity?> =` — Read a repayment template back with its payment-type options attached — they live in a separate table. Was `LoanDaoHelper.getLoanRepayTemplate`.
  _…more members; read the file._

### `core/database/src/commonMain/kotlin/kpt/core/database/loan/dao/LoanTemplateCacheDao.kt`

```kotlin
interface LoanTemplateCacheDao
```
Application + disbursement template caches (payload-blob rows).

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/loan/dao/LoanDao.kt:28</code></summary>

```kotlin
interface LoanDao :
    LoanRepaymentDao,
    LoanTemplateCacheDao {
    /** Saves `loanWithAssociations`, replacing any row with the same key. */
    @Insert(entity = LoanWithAssociationsEntity::class, onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveLoanWithAssociations(loanWithAssociations: LoanWithAssociationsEntity)
```

</details>

- `fun observeLoanTemplate(clientId: Int, productId: Int): Flow<LoanTemplateCacheEntity?>` — Observes the cached loan template for a client and product.
- `suspend fun upsertLoanTemplate(template: LoanTemplateCacheEntity)` — Inserts `template`, or replaces the row with the same key.
- `fun observeLoanDisburseTemplate(loanId: Int): Flow<LoanDisburseTemplateCacheEntity?>` — Observes the `loan_disburse_templates` row whose `loanId` is `loanId`.
- `suspend fun upsertLoanDisburseTemplate(template: LoanDisburseTemplateCacheEntity)` — Inserts `template`, or replaces the row with the same key.
- `suspend fun deleteLoanTemplate(clientId: Int, productId: Int)` — Deletes the `loan_application_templates` rows whose `clientId` is `clientId` and `productId` is `productId`.
- `suspend fun deleteAllLoanTemplates()` — Deletes every `loan_application_templates` row.
- `suspend fun deleteLoanDisburseTemplate(loanId: Int)` — Deletes the `loan_disburse_templates` rows whose `loanId` is `loanId`.
- `suspend fun deleteAllLoanDisburseTemplates()` — Deletes every `loan_disburse_templates` row.

### `core/database/src/commonMain/kotlin/kpt/core/database/loan/entity/ActualDisbursementDateEntity.kt`

```kotlin
data class ActualDisbursementDateEntity(
```
Room row for an actual disbursement date.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/loan/converter/LoanScheduleTypeConverters.kt:44</code></summary>

```kotlin
    /** Stores a `ActualDisbursementDateEntity?` in a JSON column. */
    @ColumnTypeConverter
    fun fromActualDisbursementDate(date: ActualDisbursementDateEntity?): String? {
        return date?.let { Json.encodeToString(it) }
    }

    /** Reads a `ActualDisbursementDateEntity?` back from the JSON column it is stored in. */
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/loan/entity/Loan.kt`

```kotlin
data class Loan(
```
A loan.

<details><summary>Used in the template — <code>feature/client/src/commonMain/kotlin/kpt/feature/client/loanaccounts/ClientLoanAccountsScreen.kt:298</code></summary>

```kotlin
        accountNo = loan.accountNo ?: notAvailable,
        loanProduct = loan.productName ?: notAvailable,
        originalLoan = loan.originalLoan?.let(money) ?: notAvailable,
        // A pending loan has no amounts yet, so the original showed "N/A" rather than a formatted
        // zero on both of these — kept, for the same reason the summary blanks its figures.
        amountPaid = loan.amountPaid.forPendingAware(loan, money, notAvailable),
        loanBalance = loan.loanBalance.forPendingAware(loan, money, notAvailable),
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/loan/entity/LoanAccountEntity.kt`

```kotlin
data class LoanAccountEntity(
```
Room row for a loan account.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/center/dao/CenterDao.kt:38</code></summary>

```kotlin

    /** Saves `loanAccount`, replacing any row with the same key. */
    @Insert(onConflict = OnConflictStrategy.REPLACE, entity = LoanAccountEntity::class)
    suspend fun saveLoanAccount(loanAccount: LoanAccountEntity)

    /** Saves `savingsAccount`, replacing any row with the same key. */
    @Insert(onConflict = OnConflictStrategy.REPLACE, entity = SavingsAccountEntity::class)
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/loan/entity/LoanAccountSummaryEntity.kt`

```kotlin
data class LoanAccountSummaryEntity(
```
A COLUMN, not a table. This is embedded in its parent entity and persisted by a `@ColumnTypeConverter` as a JSON string.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/loan/converter/LoanTermTypeConverters.kt:28</code></summary>

```kotlin
    /** Reads a `LoanAccountSummaryEntity?` back from the JSON column it is stored in. */
    @ColumnTypeConverter
    fun toSummary(json: String?): LoanAccountSummaryEntity? {
        return json?.let { Json.decodeFromString(it) }
    }

    /** Stores a `AmortizationType?` in a JSON column. */
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/loan/entity/LoanRepaymentRequestEntity.kt`

```kotlin
data class LoanRepaymentRequestEntity(
```
Room row for a loan repayment request.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/loan/dao/LoanRepaymentDao.kt:27</code></summary>

```kotlin
interface LoanRepaymentDao {
    /** Saves `request`, replacing any row with the same key. */
    @Insert(entity = LoanRepaymentRequestEntity::class, onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLoanRepaymentTransaction(request: LoanRepaymentRequestEntity)

    /** Saves `paymentTypeOption`, replacing any row with the same key. */
    @Insert(entity = PaymentTypeOptionEntity::class, onConflict = OnConflictStrategy.REPLACE)
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/loan/entity/LoanRepaymentResponseEntity.kt`

```kotlin
data class LoanRepaymentResponseEntity(
```
Room row for a loan repayment response.

### `core/database/src/commonMain/kotlin/kpt/core/database/loan/entity/LoanRepaymentTemplateEntity.kt`

```kotlin
data class LoanRepaymentTemplateEntity(
```
Room row for a loan repayment template.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/loan/dao/LoanRepaymentDao.kt:51</code></summary>

```kotlin

    /** Saves `template`, replacing any row with the same key. */
    @Insert(entity = LoanRepaymentTemplateEntity::class, onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLoanRepaymentTemplate(template: LoanRepaymentTemplateEntity)

    /** Reads the `LoanRepaymentTemplate` row whose `loanId` is `loanId`. */
    @Query("SELECT * FROM LoanRepaymentTemplate WHERE loanId = :loanId LIMIT 1")
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/loan/entity/LoanStatusEntity.kt`

```kotlin
data class LoanStatusEntity(
```
A COLUMN, not a table. This is embedded in its parent entity and persisted by a `@ColumnTypeConverter` as a JSON string.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/collectionsheet/entity/MeetingFallCalendar.kt:59</code></summary>

```kotlin

    /** The record's Fineract status. */
    val status: LoanStatusEntity? = null,

    /** The amount collected at the meeting. */
    val totalCollected: Int = 0,
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/loan/entity/LoanTemplate.kt`

```kotlin
data class LoanTemplate(
```
Created by Rajan Maurya on 15/07/16.

<details><summary>Used in the template — <code>feature/loan/src/commonMain/kotlin/kpt/feature/loan/grouploan/GroupLoanApplicationViewModel.kt:231</code></summary>

```kotlin

        viewModelScope.launch {
            val template = repository.groupLoanTemplate(state.groupId, productId)

            mutableStateFlow.value = if (template == null) {
                state.copy(isLoadingTemplate = false, templateError = true)
            } else {
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/loan/entity/LoanTemplateCacheEntity.kt`

```kotlin
data class LoanTemplateCacheEntity(
```
The loan-application template, cached so an officer can start a loan application out of signal.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/loan/dao/LoanTemplateCacheDao.kt:29</code></summary>

```kotlin
            "WHERE clientId = :clientId AND productId = :productId LIMIT 1",
    )
    fun observeLoanTemplate(clientId: Int, productId: Int): Flow<LoanTemplateCacheEntity?>

    /** Inserts `template`, or replaces the row with the same key. */
    @Upsert
    suspend fun upsertLoanTemplate(template: LoanTemplateCacheEntity)
```

</details>

```kotlin
data class LoanDisburseTemplateCacheEntity(
```
The disbursement template for one loan — what the disburse form needs (expected amounts, payment types, dates). Cached so a disbursement can be prepared offline and queued.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/loan/dao/LoanTemplateCacheDao.kt:37</code></summary>

```kotlin
    /** Observes the `loan_disburse_templates` row whose `loanId` is `loanId`. */
    @Query("SELECT * FROM loan_disburse_templates WHERE loanId = :loanId LIMIT 1")
    fun observeLoanDisburseTemplate(loanId: Int): Flow<LoanDisburseTemplateCacheEntity?>

    /** Inserts `template`, or replaces the row with the same key. */
    @Upsert
    suspend fun upsertLoanDisburseTemplate(template: LoanDisburseTemplateCacheEntity)
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/loan/entity/LoanTimelineEntity.kt`

```kotlin
data class LoanTimelineEntity(
```
Room row for a loan timeline.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/center/entity/CenterEntity.kt:78</code></summary>

```kotlin

    /** The dates and users of the record's lifecycle events (submitted, approved, activated, …). */
    val timeline: LoanTimelineEntity? = null,

    /** The id an external system uses for this record, if one was set. */
    val externalId: String? = null,
)
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/loan/entity/LoanTransactionTemplate.kt`

```kotlin
data class LoanTransactionTemplate(
```
Created by Rajan Maurya on 14/02/17.

<details><summary>Used in the template — <code>core/data/src/commonTest/kotlin/kpt/core/data/loan/LoanCommandRepositoryTest.kt:225</code></summary>

```kotlin
        override suspend fun getAllLoans(): List<LoanProducts> = unused()
        override suspend fun getLoansAccountTemplate(clientId: Int, productId: Int): LoanTemplate = unused()
        override suspend fun getLoanTransactionTemplate(
            loanId: Int,
            command: String?,
        ): LoanTransactionTemplate = unused()
        override suspend fun getGroupLoansAccountTemplate(groupId: Int, productId: Int): GroupLoanTemplate = unused()
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/loan/entity/LoanTypeEntity.kt`

```kotlin
data class LoanTypeEntity(
```
A COLUMN, not a table. This is embedded in its parent entity and persisted by a `@ColumnTypeConverter` as a JSON string.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/loan/converter/LoanTypeConverters.kt:43</code></summary>

```kotlin
    /** Stores a `LoanTypeEntity?` in a JSON column. */
    @ColumnTypeConverter
    fun fromLoanType(type: LoanTypeEntity?): String? {
        return type?.let { Json.encodeToString(it) }
    }

    /** Reads a `LoanTypeEntity?` back from the JSON column it is stored in. */
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/loan/entity/LoanWithAssociationsEntity.kt`

```kotlin
data class LoanWithAssociationsEntity(
```
Room row for a loan with associations.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/loan/dao/LoanDao.kt:30</code></summary>

```kotlin
    LoanTemplateCacheDao {
    /** Saves `loanWithAssociations`, replacing any row with the same key. */
    @Insert(entity = LoanWithAssociationsEntity::class, onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveLoanWithAssociations(loanWithAssociations: LoanWithAssociationsEntity)

    /** Observes the `LoanWithAssociations` row whose `id` is `loanId`. */
    @Query("SELECT * FROM LoanWithAssociations WHERE id = :loanId LIMIT 1")
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/money/converter/MoneyTypeConverters.kt`

```kotlin
class MoneyTypeConverters
```
Room 3 `ColumnTypeConverter` collection for the money-domain tables (`money_accounts`, `money_balance_snapshots`).

### `core/database/src/commonMain/kotlin/kpt/core/database/money/dao/AccountDao.kt`

```kotlin
interface AccountDao
```
Data-access object for the `money_accounts` table. Reads are reactive `Flow`s; writes are `suspend`. Standard Room 3 KMP shape.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/money/impl/AccountRepositoryImpl.kt:55</code></summary>

```kotlin
    @FromStore(AppStoreIds.Accounts) private val accountsStore: Store<Unit, List<Account>>,
    @FromStore(AppStoreIds.AccountsMutable) private val accountsWriteStore: MutableStore<String, Account>,
    private val accountDao: AccountDao,
    private val balanceSnapshotDao: BalanceSnapshotDao,
) : AccountRepository {

    override fun accountsStream(scope: CoroutineScope): ScreenDataStream<List<Account>> =
```

</details>

- `fun observeAll(): Flow<List<AccountEntity>>` — Observe all accounts, grouped by kind then name. Emits on every change.
- `fun observeById(id: String): Flow<AccountEntity?>` — Observe a single account by `id`. Emits `null` if it has been deleted.
- `suspend fun getById(id: String): AccountEntity?` — One-shot read for non-reactive callers (mappers, tests, migrations).
- `fun count(): Flow<Int>` — Reactive account count — used by the list header.
- `fun observeNetWorth(): Flow<Double>` — Reactive net worth: assets add their balance, liabilities (`LOAN`) subtract it. `COALESCE(..., 0.0)` keeps an empty table at zero rather than null.
- `fun observeTotalAssets(): Flow<Double>` — Reactive sum of asset balances (everything that is not a `LOAN`).
- `fun observeTotalLiabilities(): Flow<Double>` — Reactive sum of liability balances (`LOAN` kinds).
- `suspend fun upsert(entity: AccountEntity)` — Insert-or-replace. The `id` is the primary key, so re-saving overwrites.
- `suspend fun updateBalance(id: String, amount: Double, updatedAtMs: Long)` — Update just the balance of an account (used when a new snapshot is recorded). No-op if absent.
- `suspend fun deleteById(id: String)` — Remove an account by `id`. No-op if absent. Its snapshots are removed separately.
- `suspend fun deleteAll()` — Clears every row. Called on logout via `StoreCacheManager.clearAll()` and the store's `deleteAll`.

### `core/database/src/commonMain/kotlin/kpt/core/database/money/dao/BalanceSnapshotDao.kt`

```kotlin
interface BalanceSnapshotDao
```
Data-access object for the `money_balance_snapshots` table (append-only balance history). A single account's trend reads `observeForAccount` (newest first); the net-worth sparkline reads `observeAll` (oldest first, chronological).

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/money/impl/AccountRepositoryImpl.kt:56</code></summary>

```kotlin
    @FromStore(AppStoreIds.AccountsMutable) private val accountsWriteStore: MutableStore<String, Account>,
    private val accountDao: AccountDao,
    private val balanceSnapshotDao: BalanceSnapshotDao,
) : AccountRepository {

    override fun accountsStream(scope: CoroutineScope): ScreenDataStream<List<Account>> =
        accountsStore.asScreenStream(
```

</details>

- `fun observeForAccount(accountId: String): Flow<List<BalanceSnapshotEntity>>` — Observe one account's snapshots, newest first — for the detail screen's history + trend.
- `fun observeAll(): Flow<List<BalanceSnapshotEntity>>` — Observe every snapshot, oldest first — the chronological series the net-worth sparkline folds.
- `suspend fun insert(entity: BalanceSnapshotEntity)` — Insert-or-replace a snapshot by its `BalanceSnapshotEntity.id`.
- `suspend fun deleteForAccount(accountId: String)` — Remove every snapshot of an account — called when the account is deleted.
- `suspend fun deleteAll()` — Clears every row. Called on logout via `StoreCacheManager.clearAll()` and the store's `deleteAll`.

### `core/database/src/commonMain/kotlin/kpt/core/database/money/entity/AccountEntity.kt`

```kotlin
data class AccountEntity(
```
Persistent row for a manual financial account. Mirrors `kpt.core.model.money.Account`; mapping lives in `core/store/money/`. Stored locally only — no remote sync.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/money/impl/AccountRepositoryImpl.kt:88</code></summary>

```kotlin

    override fun accounts(): Flow<List<Account>> =
        accountDao.observeAll().map { rows -> rows.map(AccountEntity::toDomain) }

    override fun accountSnapshots(accountId: String): Flow<List<BalanceSnapshot>> =
        balanceSnapshotDao.observeForAccount(accountId).map { rows -> rows.map(BalanceSnapshotEntity::toDomain) }
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/money/entity/BalanceSnapshotEntity.kt`

```kotlin
data class BalanceSnapshotEntity(
```
Persistent row for one recorded balance of an `AccountEntity` at a point in time. Append-only history, stored locally only. Indexed by `accountId` so a single account's trend query and the deletion-on-account-removal are cheap.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/money/impl/AccountRepositoryImpl.kt:91</code></summary>

```kotlin

    override fun accountSnapshots(accountId: String): Flow<List<BalanceSnapshot>> =
        balanceSnapshotDao.observeForAccount(accountId).map { rows -> rows.map(BalanceSnapshotEntity::toDomain) }

    override fun netWorthTrend(): Flow<List<Double>> =
        combine(accountDao.observeAll(), balanceSnapshotDao.observeAll()) { accounts, snapshots ->
            // Sign per account: assets add, liabilities subtract. Snapshots arrive oldest-first, so
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/note/dao/NoteDao.kt`

```kotlin
interface NoteDao
```
Notes attached to a client (or other Fineract resource). `NoteEntity` shipped without a DAO, so notes had no read path out of Room and the feature was network-only.

<details><summary>Used in the template — <code>core/store/src/commonMain/kotlin/kpt/core/store/note/NoteStore.kt:50</code></summary>

```kotlin
fun provideNoteStore(
    service: NoteApi,
    dao: NoteDao,
): Store<NoteKey, List<Note>> = StoreFactory.createStore(
    fetcher = Fetcher.of { key: NoteKey ->
        service.retrieveListNotes(resourceType = key.resourceType, resourceId = key.resourceId)
            .map { it.toModel() }
```

</details>

- `suspend fun insertNotes(notes: List<NoteEntity>)` — Saves `notes`, replacing rows with the same key.
- `fun getNotesFor(resourceType: String, resourceId: Long): Flow<List<NoteEntity>>` — Observes the `Note` rows whose `resourceType` is `resourceType` and `clientId` is `resourceId`, ordered by `createdOn`.
- `fun observeById(id: Long): Flow<NoteEntity?>` — Observes the `Note` row whose `id` is `id`.
- `suspend fun deleteById(id: Long)` — Deletes the `Note` rows whose `id` is `id`.
- `suspend fun deleteNotesFor(resourceType: String, resourceId: Long)` — Deletes the `Note` rows whose `resourceType` is `resourceType` and `clientId` is `resourceId`.
- `suspend fun deleteAll()` — Deletes every `Note` row.
- `suspend fun replaceFor(resourceType: String, resourceId: Long, notes: List<NoteEntity>)` — Make the client's rows EXACTLY the server's list. The store's writer used `insertNotes` alone, so a note deleted on the server (or on another device) stayed in the table forever.

### `core/database/src/commonMain/kotlin/kpt/core/database/note/entity/NoteEntity.kt`

```kotlin
data class NoteEntity(
```
Room row for a note.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/note/dao/NoteDao.kt:33</code></summary>

```kotlin

    /** Saves `notes`, replacing rows with the same key. */
    @Insert(entity = NoteEntity::class, onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotes(notes: List<NoteEntity>)

    /**
     * Observes the `Note` rows whose `resourceType` is `resourceType` and `clientId` is `resourceId`, ordered by
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/office/converter/OfficeTypeConverters.kt`

```kotlin
class OfficeTypeConverters
```
Room column converters for office fields.

### `core/database/src/commonMain/kotlin/kpt/core/database/office/dao/OfficeDao.kt`

```kotlin
interface OfficeDao
```
Room queries for office rows.

<details><summary>Used in the template — <code>core/store/src/commonMain/kotlin/kpt/core/store/office/OfficeStore.kt:42</code></summary>

```kotlin
fun provideOfficeStore(
    service: OfficeApi,
    dao: OfficeDao,
): Store<Unit, List<Office>> = StoreFactory.createStore(
    fetcher = Fetcher.of { _: Unit -> service.allOffices() },
    sourceOfTruth = SourceOfTruth.of(
        reader = { _: Unit -> dao.getAllOffices().map { rows -> rows.map { it.toModel() } } },
```

</details>

- `suspend fun insertOffices(officeEntity: List<OfficeEntity>)` — Saves `officeEntity`, replacing rows with the same key.
- `fun getAllOffices(): Flow<List<OfficeEntity>>` — Observes the `Office` rows.
- `suspend fun deleteAll()` — Deletes every `Office` row.

### `core/database/src/commonMain/kotlin/kpt/core/database/office/entity/OfficeEntity.kt`

```kotlin
data class OfficeEntity(
```
Room row for an office.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/office/dao/OfficeDao.kt:26</code></summary>

```kotlin

    /** Saves `officeEntity`, replacing rows with the same key. */
    @Insert(entity = OfficeEntity::class, onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOffices(officeEntity: List<OfficeEntity>)

    /** Observes the `Office` rows. */
    @Query("SELECT * FROM Office")
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/office/entity/OfficeOpeningDateEntity.kt`

```kotlin
data class OfficeOpeningDateEntity(
```
A COLUMN, not a table. This is embedded in its parent entity and persisted by a `@ColumnTypeConverter` as a JSON string.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/office/converter/OfficeTypeConverters.kt:29</code></summary>

```kotlin
    /** Stores a `OfficeOpeningDateEntity?` in a JSON column. */
    @ColumnTypeConverter
    fun fromOfficeOpeningDate(status: OfficeOpeningDateEntity?): String? {
        return status?.let { Json.encodeToString(it) }
    }

    /** Reads a `OfficeOpeningDateEntity?` back from the JSON column it is stored in. */
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/offline/dao/OfflineSyncDao.kt`

```kotlin
interface OfflineSyncDao
```
Room queries for offline sync rows.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/offline/impl/OfflineSyncRepositoryImpl.kt:60</code></summary>

```kotlin
@RepositoryBinding(binds = OfflineSyncRepository::class)
internal class OfflineSyncRepositoryImpl(
    private val dao: OfflineSyncDao,
    @FromStore(AppStoreIds.OfflineRecord) private val recordStore: MutableStore<OfflineRecordKey, OfflineRecord>,
    @FromStore(AppStoreIds.OfflineRecordStatus)
    private val statusStore: MutableStore<OfflineRecordKey, RecordSyncStatus>,
    @FromStore(AppStoreIds.SyncJob) private val jobStore: MutableStore<SyncJobKey, SyncJob>,
```

</details>

- `fun observeRecords(userId: Long): Flow<List<OfflineRecordEntity>>` — Observes the `offline_records` rows whose `userId` is `userId`, ordered by `name COLLATE NOCASE`.
- `suspend fun records(userId: Long): List<OfflineRecordEntity>` — Reads the `offline_records` rows whose `userId` is `userId`.
- `suspend fun record(userId: Long, kind: String, id: Int): OfflineRecordEntity?` — Reads the `offline_records` row whose `userId` is `userId` and `kind` is `kind` and `id` is `id`.
- `suspend fun upsertRecord(record: OfflineRecordEntity)` — Inserts `record`, or replaces the row with the same key.
- `suspend fun insertRecord(record: OfflineRecordEntity)` — Saves `record`, replacing any row with the same `(userId, kind, id)` key, as a single `INSERT OR REPLACE` statement.
- `suspend fun setStatus(userId: Long, kind: String, id: Int, status: String)` — Sets the sync status of one record.
- `suspend fun moveStatus(userId: Long, from: String, to: String)` — Moves every record of the user in status `from` to status `to`.
- `suspend fun deleteRecord(userId: Long, kind: String, id: Int)` — Deletes the `offline_records` rows whose `userId` is `userId` and `kind` is `kind` and `id` is `id`.
- `suspend fun deleteChildren(userId: Long, parentKind: String, parentId: Int)` — Deletes the children of a parent record that the user did not choose.
- `suspend fun children(userId: Long, parentKind: String, parentId: Int): List<OfflineRecordEntity>` — Reads the `offline_records` rows whose `userId` is `userId` and `parentKind` is `parentKind` and `parentId` is `parentId`.
- `fun observeLatestJob(userId: Long): Flow<SyncJobEntity?>` — Observes the `sync_jobs` row whose `userId` is `userId`, ordered by `id`.
- `suspend fun runningJob(userId: Long): SyncJobEntity?` — Reads the user's newest running sync job, if any.
- `suspend fun insertJob(job: SyncJobEntity): Long` — Saves `job`, replacing any row with the same key.
- `suspend fun updateJob(job: SyncJobEntity)` — Inserts `job`, or replaces the row with the same key.
  _…more members; read the file._

### `core/database/src/commonMain/kotlin/kpt/core/database/offline/entity/OfflineSyncEntities.kt`

```kotlin
data class OfflineRecordEntity(
```
A centre, group or client held on the device for Offline sync — chosen by the officer or brought in through a parent. Keyed by user as well as record, so on a shared field device one officer's inventory is never shown to the next.

<details><summary>Used in the template — <code>core/data/src/commonTest/kotlin/kpt/core/data/offline/OfflineSyncRepositoryTest.kt:326</code></summary>

```kotlin
        val broken = object : OfflineSyncDao by dao {
            // download() persists via insertRecord (see OfflineSyncStores writer); inject the failure there.
            override suspend fun insertRecord(record: OfflineRecordEntity) = error("disk full")
        }

        val failure = assertFailsWith<Exception> {
            repository(broken).download(listOf(SyncTarget(RecordKind.CENTRE, 1, "North")))
```

</details>

```kotlin
data class SyncJobEntity(
```
One background download — durable so its progress survives the screen and the process. `targets` and `failures` are line-encoded (`KIND\tid\tname`, `item\treason`): they are only ever read back whole, so a child table would be ceremony.

<details><summary>Used in the template — <code>core/data/src/commonTest/kotlin/kpt/core/data/offline/OfflineSyncRepositoryTest.kt:249</code></summary>

```kotlin
        repository.download(listOf(SyncTarget(RecordKind.CENTRE, 1, "North")))
        dao.insertJob(
            SyncJobEntity(
                userId = USER,
                status = "RUNNING",
                targets = "",
                done = 0,
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/payment/entity/PaymentTypeOptionEntity.kt`

```kotlin
data class PaymentTypeOptionEntity(
```
Room row for a payment type option.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/collectionsheet/entity/CollectionSheetResponse.kt:35</code></summary>

```kotlin

    /** The payment types the user may choose from. */
    var paymentTypeOptions: List<PaymentTypeOptionEntity> = ArrayList(),

    /** The savings products the sheet covers. */
    var savingsProducts: List<SavingsProduct> = ArrayList(),
)
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/recent/dao/RecentRecordDao.kt`

```kotlin
interface RecentRecordDao
```
Room queries for recent record rows.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/recent/RecentRecordsRepository.kt:38</code></summary>

```kotlin
@RepositoryBinding(binds = RecentRecordsRepository::class)
class RecentRecordsRepositoryImpl(
    private val dao: RecentRecordDao,
    private val preferences: ForkPreferencesRepository,
) : RecentRecordsRepository {

    override val recent: Flow<List<RecentRecord>> =
```

</details>

- `fun observe(userId: Long, limit: Int): Flow<List<RecentRecordEntity>>` — Observes the user's most recently opened records, newest first.
- `suspend fun upsert(record: RecentRecordEntity)` — Saves `record`, replacing any row with the same key.
- `suspend fun trim(userId: Long, keep: Int)` — Keep the newest `keep` per user — the card shows a handful, the table never grows.
- `suspend fun record(record: RecentRecordEntity, keep: Int)` — Reopening a record moves it to the top (same key, newer time) rather than duplicating it.

### `core/database/src/commonMain/kotlin/kpt/core/database/recent/entity/RecentRecordEntity.kt`

```kotlin
data class RecentRecordEntity(
```
A record the signed-in officer opened, for Home's "Recently opened". Keyed by user as well as record, so on a shared field device one officer's history is never shown to the next.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/recent/RecentRecordsRepository.kt:58</code></summary>

```kotlin

private fun RecentRecord.toEntity(userId: Long, at: Long) =
    RecentRecordEntity(
        userId = userId,
        kind = kind.name,
        id = id,
        title = title,
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/recurringdeposit/dao/RecurringDepositDao.kt`

```kotlin
interface RecurringDepositDao
```
Room queries for recurring deposit rows.

<details><summary>Used in the template — <code>core/store/src/commonMain/kotlin/kpt/core/store/recurringdeposit/RecurringDepositTemplateStore.kt:43</code></summary>

```kotlin
fun provideRecurringDepositTemplateStore(
    service: RecurringAccountApi,
    dao: RecurringDepositDao,
): Store<Int, RecurringDepositAccountTemplate> = StoreFactory.createStore(
    fetcher = Fetcher.of { clientId: Int ->
        service.getRecurringDepositAccountTemplate(clientId = clientId, productId = null)
    },
```

</details>

- `fun observeTemplate(clientId: Int): Flow<RecurringDepositTemplateEntity?>` — Observe the cached opening template for one client.
- `suspend fun getTemplate(clientId: Int): RecurringDepositTemplateEntity?` — Reads the `recurring_deposit_templates` row whose `clientId` is `clientId`.
- `suspend fun upsert(template: RecurringDepositTemplateEntity)` — Inserts `template`, or replaces the row with the same key.
- `suspend fun deleteForClient(clientId: Int)` — Deletes the `recurring_deposit_templates` rows whose `clientId` is `clientId`.
- `suspend fun deleteAll()` — Deletes every `recurring_deposit_templates` row.

### `core/database/src/commonMain/kotlin/kpt/core/database/recurringdeposit/entity/RecurringDepositTemplateEntity.kt`

```kotlin
data class RecurringDepositTemplateEntity(
```
The recurring-deposit account-opening TEMPLATE, cached per client. `RecurringDepositAccountTemplate` is a form-options payload — ~20 nested objects (`accountChart`, `chargeOptions`, `fieldOfficerOptions`, the interest/period enums…).

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/recurringdeposit/dao/RecurringDepositDao.kt:26</code></summary>

```kotlin
    /** Observe the cached opening template for one client. */
    @Query("SELECT * FROM recurring_deposit_templates WHERE clientId = :clientId LIMIT 1")
    fun observeTemplate(clientId: Int): Flow<RecurringDepositTemplateEntity?>

    /** Reads the `recurring_deposit_templates` row whose `clientId` is `clientId`. */
    @Query("SELECT * FROM recurring_deposit_templates WHERE clientId = :clientId LIMIT 1")
    suspend fun getTemplate(clientId: Int): RecurringDepositTemplateEntity?
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/report/dao/ReportDao.kt`

```kotlin
interface ReportDao
```
Room queries for report rows.

<details><summary>Used in the template — <code>core/store/src/commonMain/kotlin/kpt/core/store/report/ReportStore.kt:39</code></summary>

```kotlin
fun provideReportStore(
    service: RunReportsApi,
    dao: ReportDao,
): Store<Unit, List<ClientReportTypeItem>> = StoreFactory.createStore(
    fetcher = Fetcher.of { _: Unit ->
        fetchReportCatalogue { category ->
            service.getReportCategories(category = category, genericResultSet = false, parameterType = true)
```

</details>

- `fun observeAll(): Flow<List<ReportTypeEntity>>` — Observes the `report_types` rows, ordered by `reportName`.
- `fun observeByCategory(category: String): Flow<List<ReportTypeEntity>>` — The catalogue is browsed by category, which is why that column is indexed.
- `fun observeParametersFor(reportId: Int): Flow<List<ReportTypeEntity>>` — Observes the `report_types` rows whose `reportId` is `reportId`.
- `suspend fun getById(reportId: Int): ReportTypeEntity?` — Reads the `report_types` row whose `reportId` is `reportId`.
- `suspend fun upsertAll(reports: List<ReportTypeEntity>)` — Inserts `reports`, or replaces rows with the same key.
- `suspend fun deleteAll()` — Deletes every `report_types` row.

### `core/database/src/commonMain/kotlin/kpt/core/database/report/entity/ReportTypeEntity.kt`

```kotlin
data class ReportTypeEntity(
```
A runnable report definition (the CATALOGUE, not a result set). Definitions are slow-changing server reference data, so caching them lets a field officer browse available reports offline.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/report/dao/ReportDao.kt:26</code></summary>

```kotlin
    /** Observes the `report_types` rows, ordered by `reportName`. */
    @Query("SELECT * FROM report_types ORDER BY reportName ASC")
    fun observeAll(): Flow<List<ReportTypeEntity>>

    /** The catalogue is browsed by category, which is why that column is indexed. */
    @Query("SELECT * FROM report_types WHERE reportCategory = :category ORDER BY reportName ASC")
    fun observeByCategory(category: String): Flow<List<ReportTypeEntity>>
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/report/mapper/ReportTypeMapper.kt`

```kotlin
fun ReportTypeEntity.toDomain(): ClientReportTypeItem = ClientReportTypeItem(
```
Maps the stored row to its domain model.

```kotlin
fun ClientReportTypeItem.toEntityOrNull(): ReportTypeEntity?
```
`(reportId, parameterId)` is the composite primary key, so a row missing either cannot be cached; the caller drops those rather than inventing a 0 that would collide.

### `core/database/src/commonMain/kotlin/kpt/core/database/savings/converter/SavingsPeriodTypeConverters.kt`

```kotlin
class SavingsPeriodTypeConverters
```
Room column converters for savings period fields.

### `core/database/src/commonMain/kotlin/kpt/core/database/savings/converter/SavingsTypeConverters.kt`

```kotlin
class SavingsTypeConverters
```
Room column converters for savings fields.

### `core/database/src/commonMain/kotlin/kpt/core/database/savings/dao/SavingsDao.kt`

```kotlin
interface SavingsDao :
```
Room queries for savings rows.

<details><summary>Used in the template — <code>core/store/src/commonMain/kotlin/kpt/core/store/queue/OfflineQueueStores.kt:120</code></summary>

```kotlin
@CacheKey(fn = "byAccount", key = "savingsTransactionQueue:{accountId}", params = ["accountId:Int"])
fun provideSavingsTransactionQueueStore(
    dao: SavingsDao,
): MutableStore<Int, SavingsAccountTransactionRequest> = StoreFactory.createOfflineMutableStore(
    sourceOfTruth = SourceOfTruth.of(
        reader = { accountId: Int -> dao.getSavingsAccountTransactionRequest(accountId).map { it?.toModel() } },
        writer = { _: Int, request: SavingsAccountTransactionRequest ->
```

</details>

- `suspend fun insertAllTransactions(transaction: List<SavingsAccountTransactionEntity>)` — Saves `transaction`, replacing rows with the same key.
- `suspend fun insertSavingsAccountWithAssociations(` — Saves ``, replacing any row with the same key.
- `suspend fun insertAllPaymentTypeOption(paymentTypeOption: List<PaymentTypeOptionEntity>)` — Saves `paymentTypeOption`, replacing rows with the same key.
- `suspend fun insertSavingsAccountTransactionTemplate(transactionTemplate: SavingsAccountTransactionTemplateEntity)` — Saves `transactionTemplate`, replacing any row with the same key.
- `suspend fun getAllTransactions(savingsAccountId: Int): List<SavingsAccountTransactionEntity>` — Reads the `TransactionTable` rows whose `savingsAccountId` is `savingsAccountId`.
- `fun getSavingsAccountTransactionTemplate(savingsAccountId: Int): Flow<SavingsAccountTransactionTemplateEntity?>` — Observes the `SavingsAccountTransactionTemplate` row whose `accountId` is `savingsAccountId`.
- `fun getSavingsAccountWithAssociations(savingsAccountId: Int): Flow<SavingsAccountWithAssociationsEntity?>` — Observes the `SavingsAccountWithAssociations` row whose `id` is `savingsAccountId`.
- `suspend fun deleteSavingsAccountWithAssociations(savingsAccountId: Int)` — Per-key clear for `savingsAccounts`' source of truth (`Store.clear(key)`).
- `suspend fun deleteAllSavingsAccountsWithAssociations()` — What the logout purge reaches through `savingsAccounts`' `deleteAll`.
- `fun getAllPaymentTypeOption(): Flow<List<PaymentTypeOptionEntity>>` — Observes the `PaymentTypeOption` rows.
- `suspend fun saveSavingsAccountWithTransactions(` — Persist a savings account with its transactions, stamping the account onto each transaction and the summary, and splitting each transaction date into columns. Was `SavingsDaoHelper.saveSavingsAccount` — now atomic across both tables.
- `val transactions = account.transactions.map { transaction ->`
- `val id = transaction.id ?: return@map transaction`
- `val shaped = account.copy(`
  _…more members; read the file._

### `core/database/src/commonMain/kotlin/kpt/core/database/savings/dao/SavingsTransactionRequestDao.kt`

```kotlin
interface SavingsTransactionRequestDao
```
Offline savings-transaction request queue.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/savings/dao/SavingsDao.kt:31</code></summary>

```kotlin
@Dao
interface SavingsDao :
    SavingsTransactionRequestDao {
    /** Saves `transaction`, replacing rows with the same key. */
    @Insert(entity = SavingsAccountTransactionEntity::class, onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllTransactions(transaction: List<SavingsAccountTransactionEntity>)
```

</details>

- `suspend fun insertSavingsAccountTransactionRequest(transactionRequest: SavingsAccountTransactionRequestEntity)` — Saves `transactionRequest`, replacing any row with the same key.
- `suspend fun updateSavingsAccountTransactionRequest(transactionRequest: SavingsAccountTransactionRequestEntity)` — Updates the stored row of `transactionRequest`.
- `suspend fun deleteSavingsAccountTransactionRequest(savingsAccountId: Int)` — Deletes the `SavingsAccountTransactionRequest` rows whose `savingAccountId` is `savingsAccountId`.
- `suspend fun deleteAllSavingsAccountTransactionRequests()` — The logout purge for the offline savings-transaction queue.
- `fun getAllSavingsAccountTransactionRequest(): Flow<List<SavingsAccountTransactionRequestEntity>>` — Observes the `SavingsAccountTransactionRequest` rows.
- `fun getSavingsAccountTransactionRequest(savingsAccountId: Int): Flow<SavingsAccountTransactionRequestEntity?>` — Observes the `SavingsAccountTransactionRequest` row whose `savingAccountId` is `savingsAccountId`.
- `suspend fun saveTransactionRequestFor(` — Queue an offline savings transaction, stamping the account, its type and the transaction kind. Was `SavingsDaoHelper.saveSavingsAccountTransaction`.

### `core/database/src/commonMain/kotlin/kpt/core/database/savings/entity/Charge.kt`

```kotlin
data class Charge(
```
A charge.

<details><summary>Used in the template — <code>feature/charge/src/commonMain/kotlin/kpt/feature/charge/form/ChargeFormScreen.kt:218</code></summary>

```kotlin

        AppTextFieldDropdown(
            value = state.selectedCharge?.name.orEmpty(),
            // The chosen CHARGE is dispatched, not its index.
            onOptionSelected = { index, _ ->
                state.chargeTypes.getOrNull(index)?.let { onAction(ChargeFormAction.OnChargeSelected(it)) }
            },
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/savings/entity/SavingAccountCurrencyEntity.kt`

```kotlin
data class SavingAccountCurrencyEntity(
```
A COLUMN, not a table. This is embedded in its parent entity and persisted by a `@ColumnTypeConverter` as a JSON string.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/collectionsheet/entity/SavingsCollectionSheet.kt:28</code></summary>

```kotlin

    /** The currency the amounts are in. */
    val currency: SavingAccountCurrencyEntity? = null,

    /** The kind of deposit account. */
    val depositAccountType: String? = null,
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/savings/entity/SavingAccountDepositTypeEntity.kt`

```kotlin
data class SavingAccountDepositTypeEntity(
```
A COLUMN, not a table. This is embedded in its parent entity and persisted by a `@ColumnTypeConverter` as a JSON string.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/center/converter/CenterTypeConverters.kt:37</code></summary>

```kotlin
    /** Stores a `SavingAccountDepositTypeEntity?` in a JSON column. */
    @ColumnTypeConverter
    fun fromDepositType(type: SavingAccountDepositTypeEntity?): String? {
        return type?.let { Json.encodeToString(it) }
    }

    /** Reads a `SavingAccountDepositTypeEntity?` back from the JSON column it is stored in. */
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/savings/entity/SavingProductsTemplate.kt`

```kotlin
class SavingProductsTemplate(
```
Created by rajan on 13/3/16.

<details><summary>Used in the template — <code>feature/savings/src/commonMain/kotlin/kpt/feature/savings/application/SavingsApplicationViewModel.kt:417</code></summary>

```kotlin
 * survived a product change and selected a different option from the new list.
 */
private fun SavingProductsTemplate.defaultSelections(): Map<SavingsField, SavingsOption> = buildMap {
    interestCompoundingPeriodTypeOptions
        .orEmpty()
        .firstOrNull { it.id == interestCompoundingPeriodType?.id }
        ?.let { o -> o.id?.let { put(SavingsField.COMPOUNDING_PERIOD, SavingsOption(it, o.value.orEmpty())) } }
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/savings/entity/SavingsAccountEntity.kt`

```kotlin
data class SavingsAccountEntity(
```
Room row for a savings account.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/center/dao/CenterDao.kt:42</code></summary>

```kotlin

    /** Saves `savingsAccount`, replacing any row with the same key. */
    @Insert(onConflict = OnConflictStrategy.REPLACE, entity = SavingsAccountEntity::class)
    suspend fun saveSavingsAccount(savingsAccount: SavingsAccountEntity)

    /** Saves `loanAccount`, replacing any row with the same key. */
    @Insert(onConflict = OnConflictStrategy.REPLACE, entity = LoanAccountEntity::class)
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/savings/entity/SavingsAccountStatusEntity.kt`

```kotlin
data class SavingsAccountStatusEntity(
```
A COLUMN, not a table. This is embedded in its parent entity and persisted by a `@ColumnTypeConverter` as a JSON string.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/savings/converter/SavingsPeriodTypeConverters.kt:67</code></summary>

```kotlin
    /** Stores a `SavingsAccountStatusEntity?` in a JSON column. */
    @ColumnTypeConverter
    fun fromSavingAccountStatus(type: SavingsAccountStatusEntity?): String? {
        return type?.let { Json.encodeToString(it) }
    }

    /** Reads a `SavingsAccountStatusEntity?` back from the JSON column it is stored in. */
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/savings/entity/SavingsAccountSummaryEntity.kt`

```kotlin
data class SavingsAccountSummaryEntity(
```
A COLUMN, not a table. This is embedded in its parent entity and persisted by a `@ColumnTypeConverter` as a JSON string.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/savings/converter/SavingsPeriodTypeConverters.kt:79</code></summary>

```kotlin
    /** Stores a `SavingsAccountSummaryEntity?` in a JSON column. */
    @ColumnTypeConverter
    fun fromSavingAccountSummary(type: SavingsAccountSummaryEntity?): String? {
        return type?.let { Json.encodeToString(it) }
    }

    /** Reads a `SavingsAccountSummaryEntity?` back from the JSON column it is stored in. */
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/savings/entity/SavingsAccountTransactionEntity.kt`

```kotlin
data class SavingsAccountTransactionEntity(
```
Room row for a savings account transaction.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/converter/ListTypeConverters.kt:60</code></summary>

```kotlin
    /** Stores a `List<SavingsAccountTransactionEntity>?` in a JSON column. */
    @ColumnTypeConverter
    fun fromListOfTransactions(list: List<SavingsAccountTransactionEntity>?): String? {
        return list?.let { Json.encodeToString(it) }
    }

    /** Reads a `List<SavingsAccountTransactionEntity>?` back from the JSON column it is stored in. */
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/savings/entity/SavingsAccountTransactionRequestEntity.kt`

```kotlin
data class SavingsAccountTransactionRequestEntity(
```
Room row for a savings account transaction request.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/savings/dao/SavingsTransactionRequestDao.kt:22</code></summary>

```kotlin
interface SavingsTransactionRequestDao {
    /** Saves `transactionRequest`, replacing any row with the same key. */
    @Insert(entity = SavingsAccountTransactionRequestEntity::class, onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavingsAccountTransactionRequest(transactionRequest: SavingsAccountTransactionRequestEntity)

    /** Updates the stored row of `transactionRequest`. */
    @Update(entity = SavingsAccountTransactionRequestEntity::class, onConflict = OnConflictStrategy.NONE)
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/savings/entity/SavingsAccountTransactionTemplateEntity.kt`

```kotlin
data class SavingsAccountTransactionTemplateEntity(
```
Room row for a savings account transaction template.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/savings/dao/SavingsDao.kt:47</code></summary>

```kotlin

    /** Saves `transactionTemplate`, replacing any row with the same key. */
    @Insert(entity = SavingsAccountTransactionTemplateEntity::class, onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavingsAccountTransactionTemplate(transactionTemplate: SavingsAccountTransactionTemplateEntity)

    /** Reads the `TransactionTable` rows whose `savingsAccountId` is `savingsAccountId`. */
    @Query("SELECT * FROM TransactionTable WHERE savingsAccountId = :savingsAccountId")
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/savings/entity/SavingsAccountWithAssociationsEntity.kt`

```kotlin
data class SavingsAccountWithAssociationsEntity(
```
Room row for a savings account with associations.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/savings/dao/SavingsDao.kt:37</code></summary>

```kotlin

    /** Saves ``, replacing any row with the same key. */
    @Insert(entity = SavingsAccountWithAssociationsEntity::class, onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavingsAccountWithAssociations(
        savingsAccountWithAssociations: SavingsAccountWithAssociationsEntity,
    )
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/savings/entity/SavingsSummaryData.kt`

```kotlin
data class SavingsSummaryData(
```
Created by Pronay Sarker on 15/08/2024 (9:49 PM)

### `core/database/src/commonMain/kotlin/kpt/core/database/savings/entity/SavingsTransactionData.kt`

```kotlin
data class SavingsTransactionData(
```
Created by Pronay Sarker on 15/08/2024 (11:12 PM)

### `core/database/src/commonMain/kotlin/kpt/core/database/savings/entity/SavingsTransactionDateEntity.kt`

```kotlin
data class SavingsTransactionDateEntity(
```
Room row for a savings transaction date.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/savings/converter/SavingsTypeConverters.kt:40</code></summary>

```kotlin
    /** Stores a `SavingsTransactionDateEntity?` in a JSON column. */
    @ColumnTypeConverter
    fun fromSavingsTransactionDate(date: SavingsTransactionDateEntity?): String? {
        return date?.let { Json.encodeToString(it) }
    }

    /** Reads a `SavingsTransactionDateEntity?` back from the JSON column it is stored in. */
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/savings/entity/SavingsTransactionTypeEntity.kt`

```kotlin
data class SavingsTransactionTypeEntity(
```
A COLUMN, not a table. This is embedded in its parent entity and persisted by a `@ColumnTypeConverter` as a JSON string.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/savings/converter/SavingsTypeConverters.kt:28</code></summary>

```kotlin
    /** Stores a `SavingsTransactionTypeEntity?` in a JSON column. */
    @ColumnTypeConverter
    fun fromTransactionType(type: SavingsTransactionTypeEntity?): String? {
        return type?.let { Json.encodeToString(it) }
    }

    /** Reads a `SavingsTransactionTypeEntity?` back from the JSON column it is stored in. */
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/security/converter/SecurityTypeConverters.kt`

```kotlin
class SecurityTypeConverters
```
Room 3 `ColumnTypeConverter`s for the security tables (F9). `DocumentType` persists as its enum `name` (TEXT). Registered on `kpt.core.database.AppDatabase` via `@ColumnTypeConverters`.

### `core/database/src/commonMain/kotlin/kpt/core/database/security/dao/SecuritySettingsDao.kt`

```kotlin
interface SecuritySettingsDao
```
Room DAO for the single-row security settings (F9).

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/security/impl/VaultRepositoryImpl.kt:54</code></summary>

```kotlin
    private val settingsWriteStore: MutableStore<String, SecuritySettings>,
    private val vaultDao: VaultDocumentDao,
    private val settingsDao: SecuritySettingsDao,
) : VaultRepository {

    override fun documents(scope: CoroutineScope): ScreenDataStream<List<VaultDocument>> =
        documentsStore.asScreenStream(
```

</details>

- `fun observe(): Flow<SecuritySettingsEntity?>` — The settings row, reactive; null until first written.
- `suspend fun upsert(settings: SecuritySettingsEntity)` — Insert or replace the settings row.
- `suspend fun clear()` — Wipe (data-wipe action + logout).

### `core/database/src/commonMain/kotlin/kpt/core/database/security/dao/VaultDocumentDao.kt`

```kotlin
interface VaultDocumentDao
```
Room DAO for the document vault (F9).

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/security/impl/VaultRepositoryImpl.kt:53</code></summary>

```kotlin
    @FromStore(AppStoreIds.SecuritySettingsMutable)
    private val settingsWriteStore: MutableStore<String, SecuritySettings>,
    private val vaultDao: VaultDocumentDao,
    private val settingsDao: SecuritySettingsDao,
) : VaultRepository {

    override fun documents(scope: CoroutineScope): ScreenDataStream<List<VaultDocument>> =
```

</details>

- `fun observeAll(): Flow<List<VaultDocumentEntity>>` — All documents, newest first.
- `fun observeById(id: String): Flow<VaultDocumentEntity?>` — One document by id, reactive; null when absent.
- `suspend fun getAll(): List<VaultDocumentEntity>` — All documents, one-shot (the wipe action enumerates ids to clear through the write store).
- `suspend fun upsert(document: VaultDocumentEntity)` — Insert or replace a document.
- `suspend fun deleteById(id: String)` — Delete a document by id.
- `suspend fun clear()` — Wipe all documents (the data-wipe action + logout).

### `core/database/src/commonMain/kotlin/kpt/core/database/security/entity/SecuritySettingsEntity.kt`

```kotlin
data class SecuritySettingsEntity(
```
Single-row security-settings record (F9) — the net-new privacy flags. App-lock / biometric / auto-lock settings live in the app-lock feature's own store, not here (no duplication).

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/security/dao/SecuritySettingsDao.kt:25</code></summary>

```kotlin
    /** The settings row, reactive; null until first written. */
    @Query("SELECT * FROM money_security_settings LIMIT 1")
    fun observe(): Flow<SecuritySettingsEntity?>

    /** Insert or replace the settings row. */
    @Upsert
    suspend fun upsert(settings: SecuritySettingsEntity)
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/security/entity/VaultDocumentEntity.kt`

```kotlin
data class VaultDocumentEntity(
```
Persistent row for a vault document's METADATA (F9). The demo keeps metadata only; a fork wires the secure-storage seam to keep the bytes. `type` uses the `kpt.core.database.security.converter.SecurityTypeConverters`.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/security/dao/VaultDocumentDao.kt:25</code></summary>

```kotlin
    /** All documents, newest first. */
    @Query("SELECT * FROM money_vault_documents ORDER BY addedAtMs DESC")
    fun observeAll(): Flow<List<VaultDocumentEntity>>

    /** One document by id, reactive; null when absent. */
    @Query("SELECT * FROM money_vault_documents WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<VaultDocumentEntity?>
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/serverconfig/dao/OwnServerDao.kt`

```kotlin
interface OwnServerDao
```
The officer's own servers on this device.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/serverconfig/impl/ServerConfigRepositoryImpl.kt:42</code></summary>

```kotlin
    @FromStore(AppStoreIds.ServerConfig) private val store: Store<Unit, ServerConfig>,
    @FromStore(AppStoreIds.ServerInstances) private val instancesStore: Store<Unit, List<ServerInstance>>,
    private val ownServerDao: OwnServerDao,
    private val probe: ServerProbe,
) : ServerConfigRepository {

    override val defaultConfig: ServerConfig = AppServerConfig.DEFAULT
```

</details>

- `fun observeAll(): Flow<List<OwnServerEntity>>` — Every saved server, in the order they were added (by first test time).
- `suspend fun upsert(server: OwnServerEntity)` — Saves `server`; the same id replaces the row, which is how an edit lands.
- `suspend fun delete(id: String)` — Deletes the server `id` from this device.

### `core/database/src/commonMain/kotlin/kpt/core/database/serverconfig/dao/ServerInstanceDao.kt`

```kotlin
interface ServerInstanceDao
```
Room queries for server instance rows.

<details><summary>Used in the template — <code>core/data/src/commonTest/kotlin/kpt/core/data/serverconfig/ServerInstancesTest.kt:48</code></summary>

```kotlin
    }

    private class MemoryDao : ServerInstanceDao {
        val rows = MutableStateFlow<List<ServerInstanceEntity>>(emptyList())
        override fun observeAll(): Flow<List<ServerInstanceEntity>> = rows
        override suspend fun insertAll(instances: List<ServerInstanceEntity>) {
            rows.value = rows.value + instances
```

</details>

- `fun observeAll(): Flow<List<ServerInstanceEntity>>` — Observes the `server_instances` rows, ordered by `position`.
- `suspend fun insertAll(instances: List<ServerInstanceEntity>)` — Saves `instances`, replacing rows with the same key.
- `suspend fun deleteAll()` — Deletes every `server_instances` row.
- `suspend fun replaceAll(instances: List<ServerInstanceEntity>)` — The fetched list REPLACES the cached one: an instance removed remotely leaves the picker.

### `core/database/src/commonMain/kotlin/kpt/core/database/serverconfig/entity/OwnServerEntity.kt`

```kotlin
data class OwnServerEntity(
```
A Mifos X server the officer added on this device (D2a "Your servers", api.yaml#local_writes saveOwnServer). Device state, not server state: no outbox, no sync.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/serverconfig/impl/ServerConfigRepositoryImpl.kt:93</code></summary>

```kotlin
}

internal fun OwnServerEntity.toModel() = ServerInstance(
    id = id,
    name = name,
    config = ServerConfig(protocol = protocol, endPoint = endPoint, apiPath = apiPath, port = port, tenant = tenant),
    testedAtMs = testedAtMs,
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/serverconfig/entity/ServerInstanceEntity.kt`

```kotlin
data class ServerInstanceEntity(
```
One server instance the officer can pick — the local source of truth for the `serverInstances` store, filled from Supabase `app_server_config` (only this app's rows).

<details><summary>Used in the template — <code>core/data/src/commonTest/kotlin/kpt/core/data/serverconfig/ServerInstancesTest.kt:49</code></summary>

```kotlin

    private class MemoryDao : ServerInstanceDao {
        val rows = MutableStateFlow<List<ServerInstanceEntity>>(emptyList())
        override fun observeAll(): Flow<List<ServerInstanceEntity>> = rows
        override suspend fun insertAll(instances: List<ServerInstanceEntity>) {
            rows.value = rows.value + instances
        }
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/shared/entity/ClientAndClientAccounts.kt`

```kotlin
class ClientAndClientAccounts
```
Model for Observable.zip. This Model used to combine the Client and ClientAccount in response of RxAndroid. Created by Rajan Maurya on 01/07/16.

### `core/database/src/commonMain/kotlin/kpt/core/database/shared/entity/ClientListArgs.kt`

```kotlin
data class ClientListArgs(
```
Navigation arguments for the client list.

### `core/database/src/commonMain/kotlin/kpt/core/database/shared/entity/DataTableDataNavigationArg.kt`

```kotlin
data class DataTableDataNavigationArg(
```
Navigation arguments for a data-table form.

### `core/database/src/commonMain/kotlin/kpt/core/database/shared/entity/GroupAndGroupAccounts.kt`

```kotlin
data class GroupAndGroupAccounts(
```
Created by Rajan Maurya on 11/09/16.

### `core/database/src/commonMain/kotlin/kpt/core/database/shared/entity/LoanAndLoanRepayment.kt`

```kotlin
class LoanAndLoanRepayment
```
Created by Rajan Maurya on 08/08/16.

### `core/database/src/commonMain/kotlin/kpt/core/database/shared/entity/SavingsAccountAndTransactionTemplate.kt`

```kotlin
class SavingsAccountAndTransactionTemplate
```
Created by Rajan Maurya on 21/08/16.

### `core/database/src/commonMain/kotlin/kpt/core/database/staff/dao/StaffDao.kt`

```kotlin
interface StaffDao
```
Created by Pronay Sarker on 14/02/2025 (1:54 AM)

<details><summary>Used in the template — <code>core/store/src/commonMain/kotlin/kpt/core/store/staff/StaffStore.kt:37</code></summary>

```kotlin
fun provideStaffStore(
    service: StaffApi,
    dao: StaffDao,
): Store<Int, List<Staff>> = StoreFactory.createStore(
    fetcher = Fetcher.of { officeId: Int -> service.getStaffForOffice(officeId) },
    sourceOfTruth = SourceOfTruth.of(
        reader = { officeId: Int -> dao.getAllStaff(officeId).map { rows -> rows.map { it.toModel() } } },
```

</details>

- `suspend fun insertStaffs(staffs: List<StaffEntity>)` — Saves `staffs`, replacing rows with the same key.
- `suspend fun insertStaff(staff: StaffEntity)` — Saves `staff`, replacing any row with the same key.
- `fun getAllStaff(officeId: Int): Flow<List<StaffEntity>>` — Observes the `Staff` rows whose `officeId` is `officeId`.
- `suspend fun deleteForOffice(officeId: Int)` — Deletes the `Staff` rows whose `officeId` is `officeId`.
- `suspend fun deleteAll()` — Deletes every `Staff` row.

### `core/database/src/commonMain/kotlin/kpt/core/database/staff/entity/StaffEntity.kt`

```kotlin
data class StaffEntity(
```
Room row for a staff member.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/staff/dao/StaffDao.kt:28</code></summary>

```kotlin

    /** Saves `staffs`, replacing rows with the same key. */
    @Insert(entity = StaffEntity::class, onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStaffs(staffs: List<StaffEntity>)

    /** Saves `staff`, replacing any row with the same key. */
    @Insert(entity = StaffEntity::class, onConflict = OnConflictStrategy.REPLACE)
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/subscriptions/converter/SubscriptionTypeConverters.kt`

```kotlin
class SubscriptionTypeConverters
```
Room 3 `ColumnTypeConverter`s for the subscriptions tables (F5). `SubscriptionKind` and `Cadence` each persist as their enum `name` (TEXT). Adding an enum entry is forward-compatible; a rename needs a data migration.

### `core/database/src/commonMain/kotlin/kpt/core/database/subscriptions/dao/SubscriptionDao.kt`

```kotlin
interface SubscriptionDao
```
Room DAO for subscriptions (F5). Reactive list + single reads; upsert + delete writes.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/subscriptions/impl/SubscriptionRepositoryImpl.kt:55</code></summary>

```kotlin
    @FromStore(AppStoreIds.SubscriptionPaymentsMutable)
    private val paymentsWriteStore: MutableStore<String, SubscriptionPayment>,
    private val subscriptionDao: SubscriptionDao,
    private val paymentDao: SubscriptionPaymentDao,
    private val accountRepository: AccountRepository,
) : SubscriptionRepository {
```

</details>

- `fun observeAll(): Flow<List<SubscriptionEntity>>` — All items, soonest-due first (the list buckets by due in-domain).
- `fun observeById(id: String): Flow<SubscriptionEntity?>` — One item by id, reactive; null when absent/deleted.
- `suspend fun getById(id: String): SubscriptionEntity?` — One item by id, one-shot (form hydrate + mark-paid advance read).
- `suspend fun upsert(subscription: SubscriptionEntity)` — Insert or replace an item.
- `suspend fun deleteById(id: String)` — Delete an item by id.
- `suspend fun clear()` — Wipe all items (logout / cache clear).

### `core/database/src/commonMain/kotlin/kpt/core/database/subscriptions/dao/SubscriptionPaymentDao.kt`

```kotlin
interface SubscriptionPaymentDao
```
Room DAO for subscription payments (F5). Per-item history + append-only inserts.

<details><summary>Used in the template — <code>core/data/src/commonMain/kotlin/kpt/core/data/subscriptions/impl/SubscriptionRepositoryImpl.kt:56</code></summary>

```kotlin
    private val paymentsWriteStore: MutableStore<String, SubscriptionPayment>,
    private val subscriptionDao: SubscriptionDao,
    private val paymentDao: SubscriptionPaymentDao,
    private val accountRepository: AccountRepository,
) : SubscriptionRepository {

    override fun subscriptions(scope: CoroutineScope): ScreenDataStream<List<Subscription>> =
```

</details>

- `fun observeForSubscription(subscriptionId: String): Flow<List<SubscriptionPaymentEntity>>` — Payments for one item, newest first.
- `fun observeAll(): Flow<List<SubscriptionPaymentEntity>>` — All payments, newest first (for the write store's reader contract).
- `suspend fun insert(payment: SubscriptionPaymentEntity)` — Insert a payment.
- `suspend fun deleteForSubscription(subscriptionId: String)` — Delete all payments for an item (when the item is deleted).
- `suspend fun clearAccountLink(accountId: String)` — Null out a deleted account's link on payments (keeps history, drops the seam).
- `suspend fun clear()` — Wipe all payments (logout / cache clear).

### `core/database/src/commonMain/kotlin/kpt/core/database/subscriptions/entity/SubscriptionEntity.kt`

```kotlin
data class SubscriptionEntity(
```
Persistent row for a recurring bill / subscription (F5). Stored locally only. Mirrors `kpt.core.model.subscriptions.Subscription`; mapping lives in `core/store/subscriptions/`.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/subscriptions/dao/SubscriptionDao.kt:25</code></summary>

```kotlin
    /** All items, soonest-due first (the list buckets by due in-domain). */
    @Query("SELECT * FROM money_subscriptions ORDER BY nextDueMs ASC")
    fun observeAll(): Flow<List<SubscriptionEntity>>

    /** One item by id, reactive; null when absent/deleted. */
    @Query("SELECT * FROM money_subscriptions WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<SubscriptionEntity?>
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/subscriptions/entity/SubscriptionPaymentEntity.kt`

```kotlin
data class SubscriptionPaymentEntity(
```
Persistent row for one payment toward a subscription (F5). Stored locally only. Mirrors `kpt.core.model.subscriptions.SubscriptionPayment`. The `subscriptionId` index keeps the per-item history read fast.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/subscriptions/dao/SubscriptionPaymentDao.kt:25</code></summary>

```kotlin
    /** Payments for one item, newest first. */
    @Query("SELECT * FROM money_subscription_payments WHERE subscriptionId = :subscriptionId ORDER BY paidAtMs DESC")
    fun observeForSubscription(subscriptionId: String): Flow<List<SubscriptionPaymentEntity>>

    /** All payments, newest first (for the write store's reader contract). */
    @Query("SELECT * FROM money_subscription_payments ORDER BY paidAtMs DESC")
    fun observeAll(): Flow<List<SubscriptionPaymentEntity>>
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/survey/converter/SurveyTypeConverters.kt`

```kotlin
class SurveyTypeConverters
```
Created by Pronay Sarker on 13/02/2025 (2:53 AM)

### `core/database/src/commonMain/kotlin/kpt/core/database/survey/dao/SurveyDao.kt`

```kotlin
interface SurveyDao
```
Created by Pronay Sarker on 12/02/2025 (9:33 PM)

<details><summary>Used in the template — <code>core/store/src/commonMain/kotlin/kpt/core/store/survey/SurveyStore.kt:37</code></summary>

```kotlin
fun provideSurveyStore(
    service: SurveyApi,
    dao: SurveyDao,
): Store<Unit, List<Survey>> = StoreFactory.createStore(
    fetcher = Fetcher.of { _: Unit -> service.allSurveys() },
    sourceOfTruth = SourceOfTruth.of(
        reader = { _: Unit -> dao.getAllSurveys().map { rows -> rows.map { it.toModel() } } },
```

</details>

- `suspend fun insertSurvey(survey: SurveyEntity)` — Saves `survey`, replacing any row with the same key.
- `suspend fun insertQuestionData(questionData: QuestionDatasEntity)` — Saves `questionData`, replacing any row with the same key.
- `suspend fun insertResponseData(responseDatas: ResponseDatasEntity)` — Saves `responseDatas`, replacing any row with the same key.
- `fun getAllSurveys(): Flow<List<SurveyEntity>>` — Observes the `Survey` rows.
- `suspend fun deleteAllSurveys()` — Deletes every `Survey` row.
- `suspend fun replaceAllSurveys(surveys: List<SurveyEntity>)` — Make the table EXACTLY the server's survey list. The store's writer inserted one by one, so a survey retired on the server stayed offered in the field.
- `fun getQuestionDatas(surveyId: Int): Flow<List<QuestionDatasEntity>>` — Observes the `QuestionDatas` rows whose `surveyId` is `surveyId`, ordered by `sequenceNo`.
- `fun getResponseDatas(questionId: Int): Flow<List<ResponseDatasEntity>>` — Observes the `ResponseDatas` rows whose `id` is `questionId`, ordered by `sequenceNo`.
- `suspend fun saveQuestionDataFor(surveyId: Int, questionData: QuestionDatasEntity): QuestionDatasEntity` — Stamp the owning survey onto question data before persisting. Was `SurveyDaoHelper`.
- `val stamped = questionData.copy(surveyId = surveyId)`
- `suspend fun saveResponseDataFor(questionId: Int, responseData: ResponseDatasEntity): ResponseDatasEntity` — Stamp the owning question onto response data before persisting. Was `SurveyDaoHelper`.
- `val stamped = responseData.copy(id = questionId)`

### `core/database/src/commonMain/kotlin/kpt/core/database/survey/entity/ComponentDatasEntity.kt`

```kotlin
data class ComponentDatasEntity(
```
Room row for a survey component.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/survey/converter/SurveyTypeConverters.kt:40</code></summary>

```kotlin
    /** Stores a `List<ComponentDatasEntity>?` in a JSON column. */
    @ColumnTypeConverter
    fun fromComponentDatasList(componentDatas: List<ComponentDatasEntity>?): String? {
        return componentDatas?.let { Json.encodeToString(it) }
    }

    /** Reads a `List<ComponentDatasEntity>?` back from the JSON column it is stored in. */
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/survey/entity/QuestionDatasEntity.kt`

```kotlin
data class QuestionDatasEntity(
```
Room row for a survey question.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/survey/converter/SurveyTypeConverters.kt:28</code></summary>

```kotlin
    /** Stores a `List<QuestionDatasEntity>?` in a JSON column. */
    @ColumnTypeConverter
    fun fromQuestionDatasList(questionDatas: List<QuestionDatasEntity>?): String? {
        return questionDatas?.let { Json.encodeToString(it) }
    }

    /** Reads a `List<QuestionDatasEntity>?` back from the JSON column it is stored in. */
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/survey/entity/ResponseDatasEntity.kt`

```kotlin
data class ResponseDatasEntity(
```
Room row for a survey answer option.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/survey/converter/SurveyTypeConverters.kt:52</code></summary>

```kotlin
    /** Stores a `List<ResponseDatasEntity>?` in a JSON column. */
    @ColumnTypeConverter
    fun fromResponseDatasList(responseDatas: List<ResponseDatasEntity>?): String? {
        return responseDatas?.let { Json.encodeToString(it) }
    }

    /** Reads a `List<ResponseDatasEntity>?` back from the JSON column it is stored in. */
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/survey/entity/SurveyEntity.kt`

```kotlin
data class SurveyEntity(
```
Room row for a survey.

<details><summary>Used in the template — <code>core/database/src/commonMain/kotlin/kpt/core/database/survey/dao/SurveyDao.kt:31</code></summary>

```kotlin

    /** Saves `survey`, replacing any row with the same key. */
    @Insert(entity = SurveyEntity::class, onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSurvey(survey: SurveyEntity)

    /** Saves `questionData`, replacing any row with the same key. */
    @Insert(entity = QuestionDatasEntity::class, onConflict = OnConflictStrategy.REPLACE)
```

</details>

### `core/database/src/commonMain/kotlin/kpt/core/database/utils/GetCurrentTimeInMillis.kt`

```kotlin
fun getCurrentTimeInMillis(): Long = Clock.System.now().toEpochMilliseconds()
```
The current wall-clock time, in milliseconds since the Unix epoch.

---

_196 type(s), 399 function(s)/property(ies); 583 carry KDoc at source; 1 authored example(s); 162 live call site(s)._
<!-- api-docs:end -->
