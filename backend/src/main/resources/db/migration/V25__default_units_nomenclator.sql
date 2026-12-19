-- Default nomenclator "UNITS" (units of measure) for every existing tenant; new tenants get it from DefaultNomenclators.
insert into nomenclator (tenant_id, code, name, structure)
select t.code, 'UNITS', 'Units of measure / Unidades de medida', 'LINEAR' from tenant t
where not exists (select 1 from nomenclator n where n.tenant_id = t.code and n.code = 'UNITS');

insert into nomenclator_item (tenant_id, nomenclator_id, parent_id, code, name, sort_order, path, active)
select n.tenant_id, n.id, null, u.code, u.name, u.ord, '/', true
from nomenclator n
join (
  select 'L' as code, 'Litro / Liter' as name, 0 as ord union all
  select 'mL' as code, 'Mililitro / Milliliter' as name, 1 as ord union all
  select 'kg' as code, 'Kilogramo / Kilogram' as name, 2 as ord union all
  select 'g' as code, 'Gramo / Gram' as name, 3 as ord union all
  select 't' as code, 'Tonelada / Tonne' as name, 4 as ord union all
  select 'u' as code, 'Unidad / Unit' as name, 5 as ord union all
  select 'heads' as code, 'Cabezas / Heads' as name, 6 as ord union all
  select 'USD' as code, 'Dólar / US dollar' as name, 7 as ord union all
  select 'USD/L' as code, 'Dólar por litro / USD per liter' as name, 8 as ord union all
  select 'USD/kg' as code, 'Dólar por kilogramo / USD per kilogram' as name, 9 as ord union all
  select '%' as code, 'Porcentaje / Percent' as name, 10 as ord union all
  select 'm' as code, 'Metro / Meter' as name, 11 as ord union all
  select 'km' as code, 'Kilómetro / Kilometer' as name, 12 as ord union all
  select 'm2' as code, 'Metro cuadrado / Square meter' as name, 13 as ord union all
  select 'ha' as code, 'Hectárea / Hectare' as name, 14 as ord union all
  select 'h' as code, 'Hora / Hour' as name, 15 as ord union all
  select 'day' as code, 'Día / Day' as name, 16 as ord
) u on 1 = 1
where n.code = 'UNITS'
  and not exists (select 1 from nomenclator_item i where i.nomenclator_id = n.id and i.code = u.code);
