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

/**
 * The `datatables` of a loan template for a product with five checked datatables, as the server
 * sends it; the `STATE_cd_ESTADO` code list is cut to its first three values.
 */
internal const val CHECKED_PRODUCT_TEMPLATE = """
    {
      "datatables": [
        {
          "applicationTableName": "m_loan",
          "registeredTableName": "DATOS_RAZON_SOCIAL",
          "columnHeaderData": [
            {"columnName":"id","columnType":"BIGINT","columnLength":64,"columnDisplayType":"INTEGER","isColumnNullable":false,"isColumnPrimaryKey":true,"isColumnUnique":true,"isColumnIndexed":true,"columnValues":[]},
            {"columnName":"loan_id","columnType":"BIGINT","columnLength":64,"columnDisplayType":"INTEGER","isColumnNullable":false,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":true,"columnValues":[]},
            {"columnName":"NOMBRE_RAZON_SOCIAL","columnType":"VARCHAR","columnLength":128,"columnDisplayType":"STRING","isColumnNullable":true,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":false,"columnValues":[]},
            {"columnName":"NO_MATRICULA","columnType":"VARCHAR","columnLength":128,"columnDisplayType":"STRING","isColumnNullable":true,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":false,"columnValues":[]},
            {"columnName":"NO_PERMISO","columnType":"VARCHAR","columnLength":128,"columnDisplayType":"STRING","isColumnNullable":true,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":false,"columnValues":[]},
            {"columnName":"NOMBRE_EMBARCACION","columnType":"VARCHAR","columnLength":128,"columnDisplayType":"STRING","isColumnNullable":true,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":false,"columnValues":[]},
            {"columnName":"MONTO_SOLICITADO","columnType":"NUMERIC","columnLength":19,"columnDisplayType":"DECIMAL","isColumnNullable":true,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":false,"columnValues":[]},
            {"columnName":"created_at","columnType":"TIMESTAMP","columnLength":6,"columnDisplayType":"DATETIME","isColumnNullable":true,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":false,"columnValues":[]},
            {"columnName":"updated_at","columnType":"TIMESTAMP","columnLength":6,"columnDisplayType":"DATETIME","isColumnNullable":true,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":false,"columnValues":[]}
          ]
        },
        {
          "applicationTableName": "m_loan",
          "registeredTableName": "DATOS_DIRECCION",
          "columnHeaderData": [
            {"columnName":"id","columnType":"BIGINT","columnLength":64,"columnDisplayType":"INTEGER","isColumnNullable":false,"isColumnPrimaryKey":true,"isColumnUnique":true,"isColumnIndexed":true,"columnValues":[]},
            {"columnName":"loan_id","columnType":"BIGINT","columnLength":64,"columnDisplayType":"INTEGER","isColumnNullable":false,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":true,"columnValues":[]},
            {"columnName":"REGION","columnType":"VARCHAR","columnLength":128,"columnDisplayType":"STRING","isColumnNullable":false,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":false,"columnValues":[]},
            {"columnName":"MUNICIPIO","columnType":"VARCHAR","columnLength":128,"columnDisplayType":"STRING","isColumnNullable":false,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":false,"columnValues":[]},
            {"columnName":"LOCALIDAD","columnType":"VARCHAR","columnLength":128,"columnDisplayType":"STRING","isColumnNullable":false,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":false,"columnValues":[]},
            {"columnName":"COLONIA","columnType":"VARCHAR","columnLength":128,"columnDisplayType":"STRING","isColumnNullable":false,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":false,"columnValues":[]},
            {"columnName":"CALLE","columnType":"VARCHAR","columnLength":128,"columnDisplayType":"STRING","isColumnNullable":false,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":false,"columnValues":[]},
            {"columnName":"NO_EXTERIOR","columnType":"VARCHAR","columnLength":128,"columnDisplayType":"STRING","isColumnNullable":false,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":false,"columnValues":[]},
            {"columnName":"NO_INTERIOR","columnType":"VARCHAR","columnLength":128,"columnDisplayType":"STRING","isColumnNullable":true,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":false,"columnValues":[]},
            {"columnName":"MANZANA","columnType":"VARCHAR","columnLength":128,"columnDisplayType":"STRING","isColumnNullable":true,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":false,"columnValues":[]},
            {"columnName":"LOTE","columnType":"VARCHAR","columnLength":128,"columnDisplayType":"STRING","isColumnNullable":true,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":false,"columnValues":[]},
            {"columnName":"CODIGO_POSTAL","columnType":"INTEGER","columnLength":32,"columnDisplayType":"INTEGER","isColumnNullable":false,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":false,"columnValues":[]},
            {"columnName":"REFERENCIA","columnType":"VARCHAR","columnLength":128,"columnDisplayType":"STRING","isColumnNullable":true,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":false,"columnValues":[]},
            {"columnName":"STATE_cd_ESTADO","columnType":"INTEGER","columnLength":32,"columnDisplayType":"CODELOOKUP","isColumnNullable":true,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":false,"columnValues":[{"id":373,"value":"AGU","score":0},{"id":416,"value":"CR-SJ","score":0},{"id":423,"value":"IN-AP","score":0}],"columnCode":"STATE"},
            {"columnName":"created_at","columnType":"TIMESTAMP","columnLength":6,"columnDisplayType":"DATETIME","isColumnNullable":true,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":false,"columnValues":[]},
            {"columnName":"updated_at","columnType":"TIMESTAMP","columnLength":6,"columnDisplayType":"DATETIME","isColumnNullable":true,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":false,"columnValues":[]}
          ]
        },
        {
          "applicationTableName": "m_loan",
          "registeredTableName": "DATOS_CONTACTO",
          "columnHeaderData": [
            {"columnName":"id","columnType":"BIGINT","columnLength":64,"columnDisplayType":"INTEGER","isColumnNullable":false,"isColumnPrimaryKey":true,"isColumnUnique":true,"isColumnIndexed":true,"columnValues":[]},
            {"columnName":"loan_id","columnType":"BIGINT","columnLength":64,"columnDisplayType":"INTEGER","isColumnNullable":false,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":true,"columnValues":[]},
            {"columnName":"TELEFONO_CELULAR","columnType":"VARCHAR","columnLength":10,"columnDisplayType":"STRING","isColumnNullable":true,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":false,"columnValues":[]},
            {"columnName":"TELEFONO_FIJO","columnType":"VARCHAR","columnLength":10,"columnDisplayType":"STRING","isColumnNullable":true,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":false,"columnValues":[]},
            {"columnName":"DONDE_VIVE_ES_cd_DONDE_VIVE_ES","columnType":"INTEGER","columnLength":32,"columnDisplayType":"CODELOOKUP","isColumnNullable":true,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":false,"columnValues":[{"id":15,"value":"PROPIA","score":0},{"id":16,"value":"FAMILIA","score":0},{"id":17,"value":"EN_PAGO","score":0},{"id":18,"value":"RENTADO","score":0},{"id":19,"value":"HIPOTECADO","score":0},{"id":20,"value":"OTRO","score":0}],"columnCode":"DONDE_VIVE_ES"},
            {"columnName":"created_at","columnType":"TIMESTAMP","columnLength":6,"columnDisplayType":"DATETIME","isColumnNullable":true,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":false,"columnValues":[]},
            {"columnName":"updated_at","columnType":"TIMESTAMP","columnLength":6,"columnDisplayType":"DATETIME","isColumnNullable":true,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":false,"columnValues":[]}
          ]
        },
        {
          "applicationTableName": "m_loan",
          "registeredTableName": "DATOS_UNIDAD_PRODUCTIVA",
          "columnHeaderData": [
            {"columnName":"id","columnType":"BIGINT","columnLength":64,"columnDisplayType":"INTEGER","isColumnNullable":false,"isColumnPrimaryKey":true,"isColumnUnique":true,"isColumnIndexed":true,"columnValues":[]},
            {"columnName":"loan_id","columnType":"BIGINT","columnLength":64,"columnDisplayType":"INTEGER","isColumnNullable":false,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":true,"columnValues":[]},
            {"columnName":"RANGO_ANIOS_cd_ANTIGUEDAD_EN_DOMICILIO","columnType":"INTEGER","columnLength":32,"columnDisplayType":"CODELOOKUP","isColumnNullable":true,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":false,"columnValues":[{"id":21,"value":"MENOS_UN_AÑO","score":0},{"id":22,"value":"DE_UNO_A_TRES_AÑOS","score":0},{"id":23,"value":"MAS_DE_TRES_AÑOS","score":0}],"columnCode":"RANGO_ANIOS"},
            {"columnName":"DEPENDIENTES_ECONOMICOS","columnType":"INTEGER","columnLength":32,"columnDisplayType":"INTEGER","isColumnNullable":true,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":false,"columnValues":[]},
            {"columnName":"GIRO_NEGOCIO","columnType":"VARCHAR","columnLength":128,"columnDisplayType":"STRING","isColumnNullable":true,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":false,"columnValues":[]},
            {"columnName":"created_at","columnType":"TIMESTAMP","columnLength":6,"columnDisplayType":"DATETIME","isColumnNullable":true,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":false,"columnValues":[]},
            {"columnName":"updated_at","columnType":"TIMESTAMP","columnLength":6,"columnDisplayType":"DATETIME","isColumnNullable":true,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":false,"columnValues":[]},
            {"columnName":"DONDE_VENDE_SUS_PRODUCTOS_cd_DONDE_VENDE_SUS_PRODUCTOS","columnType":"INTEGER","columnLength":32,"columnDisplayType":"CODELOOKUP","isColumnNullable":true,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":false,"columnValues":[{"id":24,"value":"CONSUMIDOR_FINAL_(MERCADO)","score":0},{"id":25,"value":"INTERMEDIARIO","score":0},{"id":26,"value":"EMPRESA","score":0},{"id":27,"value":"GOBIERNO_FEDERAL","score":0},{"id":28,"value":"GOBIERNO_MUNICIPAL","score":0},{"id":29,"value":"GOBIERNO_ESTATAL","score":0},{"id":30,"value":"RESTAURANTES","score":0},{"id":31,"value":"OTROS","score":0}],"columnCode":"DONDE_VENDE_SUS_PRODUCTOS"},
            {"columnName":"FECHA_INICIO_OPERACIONES","columnType":"DATE","columnLength":0,"columnDisplayType":"DATE","isColumnNullable":true,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":false,"columnValues":[]},
            {"columnName":"RANGO_ANIOS_cd_EXPERIENCIA_EN_ANIOS","columnType":"INTEGER","columnLength":32,"columnDisplayType":"CODELOOKUP","isColumnNullable":true,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":false,"columnValues":[{"id":21,"value":"MENOS_UN_AÑO","score":0},{"id":22,"value":"DE_UNO_A_TRES_AÑOS","score":0},{"id":23,"value":"MAS_DE_TRES_AÑOS","score":0}],"columnCode":"RANGO_ANIOS"},
            {"columnName":"EMPLEOS_ACTUALES","columnType":"VARCHAR","columnLength":128,"columnDisplayType":"STRING","isColumnNullable":true,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":false,"columnValues":[]},
            {"columnName":"EMPLEOS_POR_GENERAR","columnType":"INTEGER","columnLength":32,"columnDisplayType":"INTEGER","isColumnNullable":true,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":false,"columnValues":[]},
            {"columnName":"DESTINO_CREDITO","columnType":"VARCHAR","columnLength":128,"columnDisplayType":"STRING","isColumnNullable":true,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":false,"columnValues":[]},
            {"columnName":"MONTO_SUBSIDIO","columnType":"NUMERIC","columnLength":19,"columnDisplayType":"DECIMAL","isColumnNullable":true,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":false,"columnValues":[]},
            {"columnName":"MONTO_RECURSOS_PROPIOS","columnType":"NUMERIC","columnLength":19,"columnDisplayType":"DECIMAL","isColumnNullable":true,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":false,"columnValues":[]},
            {"columnName":"MONTO_PROGRAMA","columnType":"NUMERIC","columnLength":19,"columnDisplayType":"DECIMAL","isColumnNullable":true,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":false,"columnValues":[]},
            {"columnName":"AREA_DONDE_VIVE","columnType":"TEXT","columnLength":0,"columnDisplayType":"TEXT","isColumnNullable":true,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":false,"columnValues":[]},
            {"columnName":"LUGAR_AREA_PRODUCTIVA","columnType":"TEXT","columnLength":0,"columnDisplayType":"TEXT","isColumnNullable":true,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":false,"columnValues":[]},
            {"columnName":"RANGO_MESES_cd_ANTIGUEDAD_EN_DOMICILIO_MESES","columnType":"INTEGER","columnLength":32,"columnDisplayType":"CODELOOKUP","isColumnNullable":true,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":false,"columnValues":[{"id":32,"value":"UNO A TRES MESES","score":0},{"id":33,"value":"CUATRO A SEIS MESES","score":0},{"id":34,"value":"SIETE A ONCE MESES","score":0}],"columnCode":"RANGO_MESES"},
            {"columnName":"RANGO_MESES_cd_EXPERIENCIA_EN_MESES","columnType":"INTEGER","columnLength":32,"columnDisplayType":"CODELOOKUP","isColumnNullable":true,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":false,"columnValues":[{"id":32,"value":"UNO A TRES MESES","score":0},{"id":33,"value":"CUATRO A SEIS MESES","score":0},{"id":34,"value":"SIETE A ONCE MESES","score":0}],"columnCode":"RANGO_MESES"}
          ]
        },
        {
          "applicationTableName": "m_loan",
          "registeredTableName": "INSTITUCION_FINANCIERA",
          "columnHeaderData": [
            {"columnName":"id","columnType":"BIGINT","columnLength":64,"columnDisplayType":"INTEGER","isColumnNullable":false,"isColumnPrimaryKey":true,"isColumnUnique":true,"isColumnIndexed":true,"columnValues":[]},
            {"columnName":"loan_id","columnType":"BIGINT","columnLength":64,"columnDisplayType":"INTEGER","isColumnNullable":false,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":true,"columnValues":[]},
            {"columnName":"FINANCIERA_cd_FINANCIERA","columnType":"INTEGER","columnLength":32,"columnDisplayType":"CODELOOKUP","isColumnNullable":true,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":false,"columnValues":[{"id":35,"value":"BANCO","score":0},{"id":36,"value":"MICROFINANCIERA","score":0},{"id":37,"value":"PRESTAMISTA","score":0},{"id":38,"value":"CAJA DE AHORRO","score":0}],"columnCode":"FINANCIERA"},
            {"columnName":"NOMBRE","columnType":"TEXT","columnLength":0,"columnDisplayType":"TEXT","isColumnNullable":true,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":false,"columnValues":[]},
            {"columnName":"MONTO","columnType":"NUMERIC","columnLength":19,"columnDisplayType":"DECIMAL","isColumnNullable":true,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":false,"columnValues":[]},
            {"columnName":"ESTATUS_cd_ESTATUS","columnType":"INTEGER","columnLength":32,"columnDisplayType":"CODELOOKUP","isColumnNullable":true,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":false,"columnValues":[{"id":39,"value":"LIQUIDADO","score":0},{"id":40,"value":"VIGENTE","score":0},{"id":41,"value":"VENCIDO","score":0}],"columnCode":"ESTATUS"},
            {"columnName":"created_at","columnType":"TIMESTAMP","columnLength":6,"columnDisplayType":"DATETIME","isColumnNullable":true,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":false,"columnValues":[]},
            {"columnName":"updated_at","columnType":"TIMESTAMP","columnLength":6,"columnDisplayType":"DATETIME","isColumnNullable":true,"isColumnPrimaryKey":false,"isColumnUnique":false,"isColumnIndexed":false,"columnValues":[]}
          ]
        }
      ]
    }
"""

/** A loan template for a product with no datatable checks: the `datatables` key is absent. */
internal const val UNCHECKED_PRODUCT_TEMPLATE = """
    {
      "clientId": 127,
      "clientOfficeId": 4,
      "loanProductId": null,
      "loanProductName": "PAGO POR VENTANILLA",
      "isLoanProductLinkedToFloatingRate": false,
      "currency": {
        "code": "USD"
      },
      "principal": 500.000000,
      "numberOfRepayments": 24
    }
"""

/** The `datatables` array of a loan create request the server accepts for [CHECKED_PRODUCT_TEMPLATE]. */
internal const val ACCEPTED_DATATABLES = """
    [
      {"registeredTableName":"DATOS_RAZON_SOCIAL","data":{"locale":"en","dateFormat":"dd MMMM yyyy","NOMBRE_RAZON_SOCIAL":"Prueba SA","NO_MATRICULA":"M-001","NO_PERMISO":"P-001","NOMBRE_EMBARCACION":"Lancha 1","MONTO_SOLICITADO":"50000.50"}},
      {"registeredTableName":"DATOS_DIRECCION","data":{"locale":"en","dateFormat":"dd MMMM yyyy","REGION":"Centro","MUNICIPIO":"Morelia","LOCALIDAD":"Morelia","COLONIA":"Centro","CALLE":"Madero","NO_EXTERIOR":"10","NO_INTERIOR":"2","MANZANA":"5","LOTE":"7","CODIGO_POSTAL":"58000","REFERENCIA":"Frente al parque","STATE_cd_ESTADO":373}},
      {"registeredTableName":"DATOS_CONTACTO","data":{"locale":"en","dateFormat":"dd MMMM yyyy"}},
      {"registeredTableName":"DATOS_UNIDAD_PRODUCTIVA","data":{"locale":"en","dateFormat":"dd MMMM yyyy","RANGO_ANIOS_cd_ANTIGUEDAD_EN_DOMICILIO":"21","DEPENDIENTES_ECONOMICOS":3,"GIRO_NEGOCIO":"Pesca","DONDE_VENDE_SUS_PRODUCTOS_cd_DONDE_VENDE_SUS_PRODUCTOS":24,"FECHA_INICIO_OPERACIONES":"01 January 2020","RANGO_ANIOS_cd_EXPERIENCIA_EN_ANIOS":"21","EMPLEOS_ACTUALES":"2","EMPLEOS_POR_GENERAR":"1","DESTINO_CREDITO":"Motor","MONTO_SUBSIDIO":1000.25,"MONTO_RECURSOS_PROPIOS":"500","MONTO_PROGRAMA":2000,"AREA_DONDE_VIVE":"Urbana","LUGAR_AREA_PRODUCTIVA":"Puerto","RANGO_MESES_cd_ANTIGUEDAD_EN_DOMICILIO_MESES":32,"RANGO_MESES_cd_EXPERIENCIA_EN_MESES":32}},
      {"registeredTableName":"INSTITUCION_FINANCIERA","data":{"locale":"en","dateFormat":"dd MMMM yyyy","FINANCIERA_cd_FINANCIERA":35,"NOMBRE":"Banco Prueba","MONTO":"1500.75","ESTATUS_cd_ESTATUS":"39"}}
    ]
"""
