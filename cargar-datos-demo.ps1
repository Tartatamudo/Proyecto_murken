param(
    [string]$BaseUrl = "http://localhost:8080/api",
    [string]$Username = "admin",
    [string]$Password = "murken2026",
    [switch]$Force
)

$ErrorActionPreference = "Stop"
$session = New-Object Microsoft.PowerShell.Commands.WebRequestSession

function Invoke-Api {
    param(
        [string]$Method,
        [string]$Path,
        [object]$Body = $null
    )
    $uri = "$BaseUrl$Path"
    if ($null -ne $Body) {
        $json = $Body | ConvertTo-Json -Depth 10 -Compress
        $bytes = [System.Text.Encoding]::UTF8.GetBytes($json)
        return Invoke-RestMethod -Uri $uri -Method $Method -ContentType "application/json; charset=utf-8" -Body $bytes -WebSession $session
    } else {
        return Invoke-RestMethod -Uri $uri -Method $Method -WebSession $session
    }
}

Write-Host "Iniciando sesion en $BaseUrl ..." -ForegroundColor Cyan
$null = Invoke-Api -Method "POST" -Path "/auth/login" -Body @{
    username = $Username
    password = $Password
}

$existingInsumos = Invoke-Api -Method "GET" -Path "/insumos"
$existingCervezas = Invoke-Api -Method "GET" -Path "/cervezas"
if ((-not $Force) -and (($existingInsumos.Count -gt 0) -or ($existingCervezas.Count -gt 0))) {
    Write-Host "La base de datos ya contiene datos ($($existingInsumos.Count) insumos, $($existingCervezas.Count) cervezas). Usa -Force si deseas agregar mas." -ForegroundColor Yellow
    exit 0
}

Write-Host "1/7 Creando insumos cerveceros..." -ForegroundColor Cyan
$insumosDef = @(
    @{ key = "pale";     nombre = "Malta Pale Ale";          unidadMedida = "kg"; stockMinimo = 100 },
    @{ key = "pilsen";   nombre = "Malta Pilsen";            unidadMedida = "kg"; stockMinimo = 80  },
    @{ key = "caramelo"; nombre = "Malta Caramelo 60L";      unidadMedida = "kg"; stockMinimo = 25  },
    @{ key = "tostada";  nombre = "Cebada Tostada";          unidadMedida = "kg"; stockMinimo = 20  },
    @{ key = "citra";    nombre = "Lúpulo Citra";            unidadMedida = "g";  stockMinimo = 1000 },
    @{ key = "cascade";  nombre = "Lúpulo Cascade";          unidadMedida = "g";  stockMinimo = 800 },
    @{ key = "saaz";     nombre = "Lúpulo Saaz";             unidadMedida = "g";  stockMinimo = 500 },
    @{ key = "miel";     nombre = "Miel Multifloral del Sur"; unidadMedida = "kg"; stockMinimo = 15  },
    @{ key = "us05";     nombre = "Levadura SafAle US-05";   unidadMedida = "g";  stockMinimo = 300 }
)

$insumosMap = @{}
foreach ($item in $insumosDef) {
    $created = Invoke-Api -Method "POST" -Path "/insumos" -Body @{
        nombre       = $item.nombre
        unidadMedida = $item.unidadMedida
        stockMinimo  = $item.stockMinimo
    }
    $insumosMap[$item.key] = $created.id
}

Write-Host "2/7 Creando catalogo de cervezas Murken..." -ForegroundColor Cyan
$cervezasDef = @(
    @{ key = "stout"; nombre = "Murken Stout";     estilo = "Dry Irish Stout" },
    @{ key = "ipa";   nombre = "Murken IPA";       estilo = "American IPA" },
    @{ key = "lager"; nombre = "Murken Lager";     estilo = "German Pils / Lager" },
    @{ key = "amber"; nombre = "Murken Amber Ale"; estilo = "American Amber Ale" },
    @{ key = "honey"; nombre = "Murken Honey Ale"; estilo = "Golden Honey Ale" }
)

$cervezasMap = @{}
foreach ($c in $cervezasDef) {
    $created = Invoke-Api -Method "POST" -Path "/cervezas" -Body @{
        nombre = $c.nombre
        estilo = $c.estilo
    }
    $cervezasMap[$c.key] = $created.id
}

Write-Host "3/7 Creando recetas activas..." -ForegroundColor Cyan
$recetasDef = @(
    @{
        key = "ipa"
        nombre = "Cocción Murken IPA 200 L"
        cervezaId = $cervezasMap["ipa"]
        litrosRendimiento = 200
        insumos = @(
            @{ insumoId = $insumosMap["pale"];     cantidad = 50 },
            @{ insumoId = $insumosMap["caramelo"]; cantidad = 4 },
            @{ insumoId = $insumosMap["citra"];    cantidad = 900 },
            @{ insumoId = $insumosMap["cascade"];  cantidad = 400 },
            @{ insumoId = $insumosMap["us05"];     cantidad = 150 }
        )
    },
    @{
        key = "stout"
        nombre = "Cocción Murken Stout 200 L"
        cervezaId = $cervezasMap["stout"]
        litrosRendimiento = 200
        insumos = @(
            @{ insumoId = $insumosMap["pale"];     cantidad = 42 },
            @{ insumoId = $insumosMap["tostada"];  cantidad = 8 },
            @{ insumoId = $insumosMap["caramelo"]; cantidad = 3 },
            @{ insumoId = $insumosMap["cascade"];  cantidad = 300 },
            @{ insumoId = $insumosMap["us05"];     cantidad = 150 }
        )
    },
    @{
        key = "lager"
        nombre = "Cocción Murken Lager 250 L"
        cervezaId = $cervezasMap["lager"]
        litrosRendimiento = 250
        insumos = @(
            @{ insumoId = $insumosMap["pilsen"]; cantidad = 52 },
            @{ insumoId = $insumosMap["saaz"];   cantidad = 450 },
            @{ insumoId = $insumosMap["us05"];   cantidad = 150 }
        )
    },
    @{
        key = "amber"
        nombre = "Cocción Murken Amber Ale 200 L"
        cervezaId = $cervezasMap["amber"]
        litrosRendimiento = 200
        insumos = @(
            @{ insumoId = $insumosMap["pale"];     cantidad = 40 },
            @{ insumoId = $insumosMap["caramelo"]; cantidad = 9 },
            @{ insumoId = $insumosMap["cascade"];  cantidad = 450 },
            @{ insumoId = $insumosMap["us05"];     cantidad = 150 }
        )
    },
    @{
        key = "honey"
        nombre = "Cocción Murken Honey Ale 150 L"
        cervezaId = $cervezasMap["honey"]
        litrosRendimiento = 150
        insumos = @(
            @{ insumoId = $insumosMap["pilsen"];  cantidad = 30 },
            @{ insumoId = $insumosMap["miel"];    cantidad = 8 },
            @{ insumoId = $insumosMap["cascade"]; cantidad = 200 },
            @{ insumoId = $insumosMap["us05"];    cantidad = 100 }
        )
    }
)

$recetasMap = @{}
foreach ($r in $recetasDef) {
    $created = Invoke-Api -Method "POST" -Path "/recetas" -Body @{
        nombre            = $r.nombre
        cervezaId         = $r.cervezaId
        litrosRendimiento = $r.litrosRendimiento
        insumos           = $r.insumos
    }
    $recetasMap[$r.key] = $created.id
}

Write-Host "4/7 Registrando compras de insumos (y 1 anulacion de ejemplo)..." -ForegroundColor Cyan
$comprasDef = @(
    @{ insumoId = $insumosMap["pale"];     cantidad = 320;  costoUnitario = 1450; costoTotal = 464000; observacion = "Proveedor Patagonia Malt — sacos 25 kg" },
    @{ insumoId = $insumosMap["pilsen"];   cantidad = 240;  costoUnitario = 1380; costoTotal = 331200; observacion = "Maltexco entrega mensual" },
    @{ insumoId = $insumosMap["caramelo"]; cantidad = 48;   costoUnitario = 2100; costoTotal = 100800; observacion = "Malta especial Weyermann" },
    @{ insumoId = $insumosMap["tostada"];  cantidad = 34;   costoUnitario = 2250; costoTotal = 76500;  observacion = "Cebada tostada para linea Stout" },
    @{ insumoId = $insumosMap["citra"];    cantidad = 1500; costoUnitario = 48;   costoTotal = 72000;  observacion = "Pellets T90 sellados al vacio" },
    @{ insumoId = $insumosMap["cascade"];  cantidad = 3000; costoUnitario = 32;   costoTotal = 96000;  observacion = "Cosecha nacional — bolsas 1 kg" },
    @{ insumoId = $insumosMap["saaz"];     cantidad = 1400; costoUnitario = 42;   costoTotal = 58800;  observacion = "Lupulo noble para Lager" },
    @{ insumoId = $insumosMap["miel"];     cantidad = 18;   costoUnitario = 5800; costoTotal = 104400; observacion = "Apicultores locales Region de Los Rios" },
    @{ insumoId = $insumosMap["us05"];     cantidad = 1300; costoUnitario = 95;   costoTotal = 123500; observacion = "Sobres Fermentis 500 g + 100 g" }
)

foreach ($comp in $comprasDef) {
    $null = Invoke-Api -Method "POST" -Path "/compras" -Body $comp
}

$compraDuplicada = Invoke-Api -Method "POST" -Path "/compras" -Body @{
    insumoId      = $insumosMap["pale"]
    cantidad      = 25
    costoUnitario = 1450
    costoTotal    = 36250
    observacion   = "Guia 4412 ingresada dos veces"
}
$null = Invoke-Api -Method "POST" -Path "/compras/$($compraDuplicada.id)/anular" -Body @{
    motivo = "Factura ingresada por duplicado — correccion de digitacion"
}

Write-Host "5/7 Preparando lotes de produccion..." -ForegroundColor Cyan
$produccionesDef = @(
    @{ recetaId = $recetasMap["ipa"];   observacion = "Coccion turno manana — densidad inicial 1.062" },
    @{ recetaId = $recetasMap["stout"]; observacion = "Macerado escalonado — espuma cremosa optima" },
    @{ recetaId = $recetasMap["lager"]; observacion = "Maduracion en frio completada sin observaciones" },
    @{ recetaId = $recetasMap["amber"]; observacion = "Color cobrizo intenso — lote estandar" },
    @{ recetaId = $recetasMap["honey"]; observacion = "Adicion de miel pasteurizada en whirlpool" }
)

foreach ($p in $produccionesDef) {
    $null = Invoke-Api -Method "POST" -Path "/producciones/preparar" -Body $p
}

Write-Host "6/7 Embarrilando cerveza en formatos 20 L, 30 L y 50 L..." -ForegroundColor Cyan
$embarriladosDef = @(
    @{ cervezaId = $cervezasMap["ipa"];   capacidadLitros = 30; cantidadBarriles = 3; observacion = "Linea schoperas bares" },
    @{ cervezaId = $cervezasMap["ipa"];   capacidadLitros = 50; cantidadBarriles = 1; observacion = "Evento fin de semana" },
    @{ cervezaId = $cervezasMap["stout"]; capacidadLitros = 20; cantidadBarriles = 4; observacion = "Formato bares boutique" },
    @{ cervezaId = $cervezasMap["stout"]; capacidadLitros = 30; cantidadBarriles = 2; observacion = "Stock camara fria" },
    @{ cervezaId = $cervezasMap["lager"]; capacidadLitros = 50; cantidadBarriles = 2; observacion = "Alta rotacion" },
    @{ cervezaId = $cervezasMap["lager"]; capacidadLitros = 30; cantidadBarriles = 2; observacion = "Pedidos restaurantes" },
    @{ cervezaId = $cervezasMap["amber"]; capacidadLitros = 30; cantidadBarriles = 3; observacion = "Lote Amber barriles 30 L" },
    @{ cervezaId = $cervezasMap["honey"]; capacidadLitros = 20; cantidadBarriles = 3; observacion = "Edicion miel en 20 L" }
)

foreach ($e in $embarriladosDef) {
    $null = Invoke-Api -Method "POST" -Path "/barriles/embarrilar" -Body $e
}

$embErroneo = Invoke-Api -Method "POST" -Path "/barriles/embarrilar" -Body @{
    cervezaId        = $cervezasMap["lager"]
    capacidadLitros  = 20
    cantidadBarriles = 1
    observacion      = "Registro de prueba"
}
$null = Invoke-Api -Method "POST" -Path "/barriles/embarrilados/$($embErroneo.id)/anular" -Body @{
    motivo = "Se selecciono formato 20 L por error en lugar de mantener a granel"
}

Write-Host "7/7 Registrando ventas por barril y a granel (mas 1 anulacion)..." -ForegroundColor Cyan
$ventasDef = @(
    @{
        cervezaId             = $cervezasMap["ipa"]
        tipoVenta             = "BARRIL"
        capacidadBarrilLitros = 30
        cantidadBarriles      = 2
        precioUnitario        = 88000
        precioTotal           = 176000
        observacion           = "Despacho Bar El Puerto"
    },
    @{
        cervezaId             = $cervezasMap["lager"]
        tipoVenta             = "BARRIL"
        capacidadBarrilLitros = 50
        cantidadBarriles      = 1
        precioUnitario        = 128000
        precioTotal           = 128000
        observacion           = "Feria Costanera — pago transferencia"
    },
    @{
        cervezaId             = $cervezasMap["stout"]
        tipoVenta             = "BARRIL"
        capacidadBarrilLitros = 20
        cantidadBarriles      = 2
        precioUnitario        = 64000
        precioTotal           = 128000
        observacion           = "Restobar Austral"
    },
    @{
        cervezaId      = $cervezasMap["amber"]
        tipoVenta      = "GRANEL"
        litros         = 25
        precioUnitario = 2900
        precioTotal    = 72500
        observacion    = "Recarga growlers taproom viernes"
    },
    @{
        cervezaId      = $cervezasMap["honey"]
        tipoVenta      = "GRANEL"
        litros         = 18
        precioUnitario = 3200
        precioTotal    = 57600
        observacion    = "Venta directa sala cervecera"
    }
)

foreach ($v in $ventasDef) {
    $null = Invoke-Api -Method "POST" -Path "/ventas" -Body $v
}

$ventaReprogramada = Invoke-Api -Method "POST" -Path "/ventas" -Body @{
    cervezaId             = $cervezasMap["amber"]
    tipoVenta             = "BARRIL"
    capacidadBarrilLitros = 30
    cantidadBarriles      = 1
    precioUnitario        = 84000
    precioTotal           = 84000
    observacion           = "Pedido Pub Rio Cruces"
}
$null = Invoke-Api -Method "POST" -Path "/ventas/$($ventaReprogramada.id)/anular" -Body @{
    motivo = "Cliente solicito reprogramar entrega para la proxima semana"
}

$dash = Invoke-Api -Method "GET" -Path "/dashboard"
Write-Host ""
Write-Host "Datos de demostracion cargados con exito:" -ForegroundColor Green
Write-Host " - Insumos en stock: $($dash.saldos.insumos.Count)"
Write-Host " - Cervezas activas: $($dash.saldos.cervezas.Count)"
Write-Host " - Formatos de barril con stock: $($dash.saldos.barriles.Count)"
Write-Host " - Alertas activas actuales: $($dash.totalAlertasActivas)"
