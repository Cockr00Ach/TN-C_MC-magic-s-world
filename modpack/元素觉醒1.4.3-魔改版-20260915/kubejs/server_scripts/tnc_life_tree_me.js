// AE2 supplies the menu only. Tree sap, not network hardware, powers storage.
ServerEvents.recipes(event => {
  if (!Platform.isLoaded('ae2')) return
  for (const part of ['drive','chest','terminal','storage_bus','vibration_chamber','fluix_glass_cable']) {
    event.remove({output:'ae2:' + part})
  }
  for (const size of ['1k','4k','16k','64k','256k']) {
    event.remove({output:'ae2:item_storage_cell_' + size})
  }
})
