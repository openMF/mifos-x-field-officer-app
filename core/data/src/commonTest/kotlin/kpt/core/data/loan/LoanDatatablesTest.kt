/*
 * Copyright 2026 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.data.loan

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kpt.core.data.datatable.toEntry
import kpt.core.data.datatable.validate
import kpt.core.model.datatable.DataTable
import kpt.core.model.datatable.DatatableEntry
import kpt.core.model.datatable.DatatableField
import kpt.core.model.datatable.DatatableFieldError
import kpt.core.model.datatable.DatatableFieldType
import kpt.core.model.datatable.DatatableForm
import kpt.core.model.datatable.EntityDatatableCheck
import kpt.core.model.loan.LoanTemplate
import kpt.core.store.mapping.toEntity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Loan datatable forms, validation and entries, run on the server's own template and request JSON. */
class LoanDatatablesTest {

    private val forms = decode(CHECKED_PRODUCT_TEMPLATE).requiredDatatables()

    @Test
    fun everyCheckedDatatableBecomesAFormInServerOrder() {
        assertEquals(TABLES, forms.map { it.name })
    }

    @Test
    fun forProduct_dropsAProductScopedDatatableForAProductItIsNotListedFor() {
        val tables = listOf(dt("contactInfo"), dt("extraForProduct1"))
        // "extraForProduct1" is scoped to product 1 only; "contactInfo" is scoped to every product.
        val checks = listOf(
            loanCheck(datatable = "extraForProduct1", productId = 1),
            loanCheck(datatable = "contactInfo", productId = 0),
        )
        // Product 1 gets both; a product the scoped datatable is not listed for gets only the shared one.
        assertEquals(listOf("contactInfo", "extraForProduct1"), tables.forProduct(checks, productId = 1).names())
        assertEquals(listOf("contactInfo"), tables.forProduct(checks, productId = 2).names())
    }

    @Test
    fun forProduct_keepsEveryDatatableWhenNoLoanChecksApply() {
        val tables = listOf(dt("a"), dt("b"))
        // Only a CLIENT check — nothing scopes a loan datatable to a product, so none is dropped.
        val clientOnly = listOf(EntityDatatableCheck(entity = "m_client", datatableName = "a", productId = 1))
        assertEquals(listOf("a", "b"), tables.forProduct(clientOnly, productId = 1).names())
        // And with no checks at all: fail-open, keep everything.
        assertEquals(listOf("a", "b"), tables.forProduct(emptyList(), productId = 1).names())
    }

    private fun dt(name: String) = DataTable(registeredTableName = name)

    private fun loanCheck(datatable: String, productId: Int) =
        EntityDatatableCheck(entity = "m_loan", datatableName = datatable, productId = productId)

    private fun List<DataTable>.names() = mapNotNull { it.registeredTableName }

    @Test
    fun serverFilledColumnsAreNotOffered() {
        val offered = forms.flatMap { form -> form.fields.map { it.name } }

        assertTrue(offered.none { it in setOf("id", "loan_id", "created_at", "updated_at") })
        assertEquals(listOf(5, 12, 3, 16, 4), forms.map { it.fields.size })
    }

    @Test
    fun eachColumnTakesTheInputItsDisplayTypeNames() {
        assertEquals(DatatableFieldType.TEXT_LINE, field("DATOS_RAZON_SOCIAL", "NOMBRE_RAZON_SOCIAL").type)
        assertEquals(DatatableFieldType.DECIMAL, field("DATOS_RAZON_SOCIAL", "MONTO_SOLICITADO").type)
        assertEquals(DatatableFieldType.INTEGER, field("DATOS_DIRECCION", "CODIGO_POSTAL").type)
        assertEquals(DatatableFieldType.DATE, field("DATOS_UNIDAD_PRODUCTIVA", "FECHA_INICIO_OPERACIONES").type)
        assertEquals(DatatableFieldType.TEXT_BLOCK, field("DATOS_UNIDAD_PRODUCTIVA", "AREA_DONDE_VIVE").type)
        assertEquals(DatatableFieldType.CODE, field("DATOS_DIRECCION", "STATE_cd_ESTADO").type)
    }

    @Test
    fun aCodeColumnIsLabelledWithoutItsCodeAndOffersItsValues() {
        val state = field("DATOS_DIRECCION", "STATE_cd_ESTADO")

        assertEquals("STATE", state.label)
        assertEquals(3, state.options.size)
        assertEquals(373, state.options.first().id)
        assertTrue(field("DATOS_DIRECCION", "CODIGO_POSTAL").options.isEmpty())
    }

    @Test
    fun codeColumnsSharingACodeKeepTheirCodeInTheLabel() {
        assertEquals(
            "RANGO_ANIOS (ANTIGUEDAD_EN_DOMICILIO)",
            field("DATOS_UNIDAD_PRODUCTIVA", "RANGO_ANIOS_cd_ANTIGUEDAD_EN_DOMICILIO").label,
        )
        assertEquals(
            "RANGO_ANIOS (EXPERIENCIA_EN_ANIOS)",
            field("DATOS_UNIDAD_PRODUCTIVA", "RANGO_ANIOS_cd_EXPERIENCIA_EN_ANIOS").label,
        )
        forms.forEach { form ->
            val labels = form.fields.map { it.label }
            assertEquals(labels.size, labels.toSet().size, form.name)
        }
    }

    @Test
    fun onlySingleLineTextCarriesALengthLimit() {
        assertEquals(10, field("DATOS_CONTACTO", "TELEFONO_CELULAR").maxLength)
        assertEquals(128, field("DATOS_RAZON_SOCIAL", "NOMBRE_RAZON_SOCIAL").maxLength)
        assertNull(field("DATOS_RAZON_SOCIAL", "MONTO_SOLICITADO").maxLength)
        assertNull(field("DATOS_DIRECCION", "STATE_cd_ESTADO").maxLength)
    }

    @Test
    fun onlyNotNullColumnsAreRequired() {
        val required = forms.flatMap { form -> form.fields.filter { it.required }.map { form.name to it.name } }

        assertEquals(DIRECCION_REQUIRED.map { "DATOS_DIRECCION" to it }, required)
    }

    @Test
    fun aProductWithoutChecksHasNoForms() {
        assertEquals(emptyList(), decode(UNCHECKED_PRODUCT_TEMPLATE).requiredDatatables())
    }

    @Test
    fun nullEntriesInTheListAreSkipped() {
        val withNulls = CHECKED_PRODUCT_TEMPLATE
            .replaceFirst("\"datatables\": [", "\"datatables\": [null, ")
            .replaceFirst("\"registeredTableName\": \"DATOS_DIRECCION\"", "\"registeredTableName\": null")

        assertEquals(TABLES - "DATOS_DIRECCION", decode(withNulls).requiredDatatables().map { it.name })
    }

    @Test
    fun aNullListReadsAsNoForms() {
        assertEquals(emptyList(), decode("""{"datatables": null}""").requiredDatatables())
    }

    @Test
    fun aTableWithNoFillableColumnsIsStillAForm() {
        val template = decode(
            """
            {"datatables": [{"registeredTableName": "ONLY_KEYS", "columnHeaderData": [
              {"columnName": "id", "columnDisplayType": "INTEGER", "isColumnNullable": false, "isColumnPrimaryKey": true},
              {"columnName": "loan_id", "columnDisplayType": "INTEGER", "isColumnNullable": false}
            ]}]}
            """,
        )

        assertEquals(listOf(DatatableForm(name = "ONLY_KEYS", fields = emptyList())), template.requiredDatatables())
    }

    @Test
    fun aCachedTemplateKeepsItsDatatables() {
        val template = decode(CHECKED_PRODUCT_TEMPLATE)
        val cached = cacheJson.encodeToString(template.toEntity())

        assertEquals(forms, cacheJson.decodeFromString<LoanTemplate>(cached).requiredDatatables())
    }

    @Test
    fun aBlankFormIsRefusedOnlyForItsRequiredFields() {
        forms.filter { it.name != "DATOS_DIRECCION" }.forEach { assertEquals(emptyMap(), it.validate(emptyMap())) }

        assertEquals(
            DIRECCION_REQUIRED.associateWith { DatatableFieldError.REQUIRED },
            form("DATOS_DIRECCION").validate(mapOf("REGION" to "  ")),
        )
    }

    @Test
    fun theAcceptedInputPassesValidation() {
        forms.forEach { assertEquals(emptyMap(), it.validate(FORM_INPUT[it.name].orEmpty()), it.name) }
    }

    @Test
    fun valuesTheColumnCannotTakeAreRefused() {
        val direccion = FORM_INPUT.getValue("DATOS_DIRECCION") +
            mapOf("CODIGO_POSTAL" to "58A00", "STATE_cd_ESTADO" to "999999")

        assertEquals(
            mapOf(
                "CODIGO_POSTAL" to DatatableFieldError.NOT_A_NUMBER,
                "STATE_cd_ESTADO" to DatatableFieldError.UNKNOWN_OPTION,
            ),
            form("DATOS_DIRECCION").validate(direccion),
        )
        assertEquals(
            mapOf("TELEFONO_CELULAR" to DatatableFieldError.TOO_LONG),
            form("DATOS_CONTACTO").validate(mapOf("TELEFONO_CELULAR" to "44312345678")),
        )
        assertEquals(
            mapOf("FECHA_INICIO_OPERACIONES" to DatatableFieldError.NOT_A_DATE),
            form("DATOS_UNIDAD_PRODUCTIVA").validate(mapOf("FECHA_INICIO_OPERACIONES" to "01/01/2020")),
        )
    }

    @Test
    fun numbersMustBePlainDigits() {
        val razonSocial = form("DATOS_RAZON_SOCIAL")
        val direccion = form("DATOS_DIRECCION")

        listOf("1,500", "1e5", "NaN", "12.").forEach { typed ->
            val errors = razonSocial.validate(mapOf("MONTO_SOLICITADO" to typed))
            assertEquals(DatatableFieldError.NOT_A_NUMBER, errors["MONTO_SOLICITADO"], typed)
        }
        assertEquals(emptyMap(), razonSocial.validate(mapOf("MONTO_SOLICITADO" to " 50000.50 ")))

        val errors = direccion.validate(FORM_INPUT.getValue("DATOS_DIRECCION") + ("CODIGO_POSTAL" to "580.5"))
        assertEquals(mapOf("CODIGO_POSTAL" to DatatableFieldError.NOT_A_NUMBER), errors)
    }

    @Test
    fun theEntriesMatchARequestTheServerAccepts() {
        val accepted = Json.parseToJsonElement(ACCEPTED_DATATABLES).jsonArray

        assertEquals(accepted.contents(), forms.map { it.toEntry(FORM_INPUT[it.name].orEmpty()) }.contents())
    }

    @Test
    fun aFormLeftBlankStillSendsAnEntry() {
        val entry = form("DATOS_CONTACTO").toEntry(mapOf("TELEFONO_CELULAR" to "  ", "TELEFONO_FIJO" to ""))

        assertEquals("DATOS_CONTACTO", entry.registeredTableName)
        assertEquals(setOf("locale", "dateFormat"), entry.data.keys)
    }

    @Test
    fun numbersAndCodesAreSentAsJsonNumbersAndDecimalsAsTyped() {
        val direccion = form("DATOS_DIRECCION").toEntry(mapOf("CODIGO_POSTAL" to "58000", "STATE_cd_ESTADO" to "373"))
        val razonSocial = form("DATOS_RAZON_SOCIAL").toEntry(mapOf("MONTO_SOLICITADO" to "50000.50"))

        assertFalse(direccion.data.getValue("CODIGO_POSTAL").isString)
        assertFalse(direccion.data.getValue("STATE_cd_ESTADO").isString)
        assertTrue(razonSocial.data.getValue("MONTO_SOLICITADO").isString)
        assertEquals("50000.50", razonSocial.data.getValue("MONTO_SOLICITADO").content)
    }

    @Test
    fun aDateIsSentAsTheUtcDayThePickerReported() {
        val unidad = form("DATOS_UNIDAD_PRODUCTIVA")

        listOf(JAN_1_2020, JAN_1_2020_LAST_MS).forEach { millis ->
            val data = unidad.toEntry(mapOf("FECHA_INICIO_OPERACIONES" to millis)).data
            assertEquals("01 January 2020", data.getValue("FECHA_INICIO_OPERACIONES").content, millis)
        }
    }

    @Test
    fun aBooleanIsAlwaysSent() {
        val active = DatatableField(
            name = "ACTIVE",
            label = "ACTIVE",
            type = DatatableFieldType.BOOLEAN,
            required = true,
            maxLength = null,
            options = emptyList(),
        )
        val form = DatatableForm(name = "FLAGS", fields = listOf(active))

        assertEquals(emptyMap(), form.validate(emptyMap()))
        assertEquals("false", form.toEntry(emptyMap()).data.getValue("ACTIVE").content)
        assertEquals("true", form.toEntry(mapOf("ACTIVE" to "true")).data.getValue("ACTIVE").content)
    }

    private fun form(name: String): DatatableForm = forms.single { it.name == name }

    private fun field(table: String, column: String): DatatableField = form(table).fields.single { it.name == column }

    private companion object {
        /** The JSON settings the network client reads server responses with. */
        val serverJson = Json {
            isLenient = true
            ignoreUnknownKeys = true
            explicitNulls = false
            coerceInputValues = true
        }

        /** The JSON settings the loan template cache reads and writes with. */
        val cacheJson = Json { ignoreUnknownKeys = true }

        val TABLES = listOf(
            "DATOS_RAZON_SOCIAL",
            "DATOS_DIRECCION",
            "DATOS_CONTACTO",
            "DATOS_UNIDAD_PRODUCTIVA",
            "INSTITUCION_FINANCIERA",
        )

        /** UTC midnight on 1 January 2020, the value a date picker reports for that day. */
        const val JAN_1_2020 = "1577836800000"

        /** The last millisecond of 1 January 2020 in UTC. */
        const val JAN_1_2020_LAST_MS = "1577923199999"

        /** The raw form input, per table and column, that yields [ACCEPTED_DATATABLES]. */
        val FORM_INPUT: Map<String, Map<String, String>> = mapOf(
            "DATOS_RAZON_SOCIAL" to mapOf(
                "NOMBRE_RAZON_SOCIAL" to "Prueba SA",
                "NO_MATRICULA" to "M-001",
                "NO_PERMISO" to "P-001",
                "NOMBRE_EMBARCACION" to "Lancha 1",
                "MONTO_SOLICITADO" to "50000.50",
            ),
            "DATOS_DIRECCION" to mapOf(
                "REGION" to "Centro",
                "MUNICIPIO" to "Morelia",
                "LOCALIDAD" to "Morelia",
                "COLONIA" to "Centro",
                "CALLE" to "Madero",
                "NO_EXTERIOR" to "10",
                "NO_INTERIOR" to "2",
                "MANZANA" to "5",
                "LOTE" to "7",
                "CODIGO_POSTAL" to "58000",
                "REFERENCIA" to "Frente al parque",
                "STATE_cd_ESTADO" to "373",
            ),
            "DATOS_CONTACTO" to emptyMap(),
            "DATOS_UNIDAD_PRODUCTIVA" to mapOf(
                "RANGO_ANIOS_cd_ANTIGUEDAD_EN_DOMICILIO" to "21",
                "DEPENDIENTES_ECONOMICOS" to "3",
                "GIRO_NEGOCIO" to "Pesca",
                "DONDE_VENDE_SUS_PRODUCTOS_cd_DONDE_VENDE_SUS_PRODUCTOS" to "24",
                "FECHA_INICIO_OPERACIONES" to JAN_1_2020,
                "RANGO_ANIOS_cd_EXPERIENCIA_EN_ANIOS" to "21",
                "EMPLEOS_ACTUALES" to "2",
                "EMPLEOS_POR_GENERAR" to "1",
                "DESTINO_CREDITO" to "Motor",
                "MONTO_SUBSIDIO" to "1000.25",
                "MONTO_RECURSOS_PROPIOS" to "500",
                "MONTO_PROGRAMA" to "2000",
                "AREA_DONDE_VIVE" to "Urbana",
                "LUGAR_AREA_PRODUCTIVA" to "Puerto",
                "RANGO_MESES_cd_ANTIGUEDAD_EN_DOMICILIO_MESES" to "32",
                "RANGO_MESES_cd_EXPERIENCIA_EN_MESES" to "32",
            ),
            "INSTITUCION_FINANCIERA" to mapOf(
                "FINANCIERA_cd_FINANCIERA" to "35",
                "NOMBRE" to "Banco Prueba",
                "MONTO" to "1500.75",
                "ESTATUS_cd_ESTATUS" to "39",
            ),
        )

        /** The `NOT NULL` columns of `DATOS_DIRECCION`, in server order. */
        val DIRECCION_REQUIRED = listOf(
            "REGION",
            "MUNICIPIO",
            "LOCALIDAD",
            "COLONIA",
            "CALLE",
            "NO_EXTERIOR",
            "CODIGO_POSTAL",
        )

        fun decode(body: String): LoanTemplate = serverJson.decodeFromString(body)

        /** Each entry's table name and values as text, so `"58000"` and `58000` compare equal. */
        fun JsonArray.contents(): List<Pair<String, Map<String, String>>> = map { entry ->
            val row = entry.jsonObject
            row.getValue("registeredTableName").jsonPrimitive.content to
                row.getValue("data").jsonObject.mapValues { it.value.jsonPrimitive.content }
        }

        fun List<DatatableEntry>.contents(): List<Pair<String, Map<String, String>>> =
            map { entry -> entry.registeredTableName to entry.data.mapValues { it.value.content } }
    }
}
