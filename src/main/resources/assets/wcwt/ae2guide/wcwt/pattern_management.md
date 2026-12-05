---
navigation:
  parent: wcwt/index.md
  title: Pattern Management
  icon: ae2:pattern_provider
  position: 40
---
# Pattern Management

Pattern management lists pattern providers accessible on the current ME network. It can locate providers, edit their slots, save cached patterns in order, and automatically upload a newly encoded pattern to a chosen destination.

## Prepare Provider Names

Mappings and automatic upload target the **provider group name** shown in the list. Give different jobs clear, distinct names such as “Enriching”, “Compressing”, and “Smelting”.

- Physical providers with exactly the same display name are treated as one group. WCWT tries each member until it finds a writable empty slot.
- Give providers for different jobs different names so the recipe goes to the intended machine.
- A provider must be online, loaded, and have a writable empty pattern slot.

## Find and Operate a Provider

1. Enter a provider name, mapping alias, or text accepted by the current search mode in **Provider Search**.
2. Choose the name/content search mode as needed, and switch display mode among all, visible, and non-full providers.
3. Select a provider row to inspect its slots or use the row's upload button to send an encoded pattern manually.
4. Use Highlight to mark its world position. This calls ExtendedAE's client highlight renderer and therefore requires ExtendedAE.
5. Use Open UI to open the machine or container on the provider's output side. WCWT implements this remote-opening path itself; ExtendedAE Plus is not required.

Highlighting can fail when ExtendedAE is absent or location data is unavailable. Opening can fail when the chunk is unloaded, facing changed, the output side has no menu, the dimension is unavailable, the network has rebuilt, or permission is denied.

## Save Cached Patterns

1. Put encoded patterns into the cache in the desired order.
2. Find and select the destination provider.
3. Confirm that its group has enough empty slots.
4. Press **Save cached patterns to this provider in order**.
5. WCWT inserts patterns in cache-slot order into available slots in that provider group.

That target belongs only to this action. Later Shift-moving from player inventory uses the provider currently shown and selected, not the previous destination. Provider slots use immediate client prediction followed by server confirmation without an extra full-provider scan for adjacent moves.

## What a Search Mapping Does

A mapping converts a recipe-type key recorded by JEI or EMI into the provider group name displayed by WCWT. Its direction is fixed:

- Upper **Provider Search**: source recipe-type key or alias.
- Lower **Mapping Edit**: exact destination provider group name, such as “Enriching”.

The mapping editor requires ExtendedAE Plus. It saves mappings in the current client's **config/extendedae_plus/recipe_type_names.json**. Copy the file when moving to another computer, game directory, or client instance.

## Create a Mapping for the First Time

1. Read the exact destination group name from the provider list, including spaces and symbols.
2. Enable **Automatic Upload**. Open the processing recipe in JEI or EMI and press its **+** button to fill the pattern encoder.
3. Read the source key in the upper **Provider Search** field. Leave it there. If you already know the source key, you can enter it directly.
4. In the lower **Mapping Edit** field, type the exact destination group name and press **Add Mapping**. Check that the list shows the intended group.
5. Transfer the same recipe again, check the inputs and outputs, then press **Encode**.

Ordinary crafting patterns use the built-in **crafting** key. Processing patterns use the key supplied by JEI or EMI for that recipe type.

## Edit, Delete, and Reload Mappings

### Change a destination

1. Re-enter the original source key in **Provider Search**. After adding, the field displays the resolved target, so the source key must be entered again.
2. Enter the new provider group name in **Mapping Edit**.
3. Press **Add Mapping** again. The same source key is updated to the new target.
4. Confirm that only the new destination group remains.

### Delete mappings

1. Enter the **destination provider display name** in Mapping Edit, not the source key.
2. Press **Delete Mapping**.
3. The result count is the number removed. Every source key pointing to that destination is deleted together.

### Reload an external edit

1. Save changes to **config/extendedae_plus/recipe_type_names.json**.
2. Return to the terminal and press **Reload Mapping**.
3. Re-enter a source key and verify the new destination. Keep the JSON valid.

**Cancel** only clears the two fields; it does not delete saved mappings.

## Automatically Upload a Specific Pattern

1. Confirm that the destination is online, correctly named, and has an empty slot. Enable ExtendedAE Plus's unique-match automatic upload option.
2. Put a blank pattern in the encoder and choose the correct crafting or processing mode.
3. Enable **Automatic Upload**. This state is stored on the current terminal item.
4. For processing, transfer the **exact recipe about to be encoded** from JEI or EMI again. This refreshes the pending recipe-type key; do not rely on a different recipe transferred much earlier.
5. Verify inputs, outputs, substitutions, and quantities. Check that the transferred search term in **Provider Search** matches the intended group.
6. Press **Encode**. WCWT resolves the transferred recipe key through the mapping. The selected row is used for manual operations.
7. Upload proceeds only when one distinct provider group is identified. Physical providers sharing that name are tried in order for an empty slot.
8. Success displays a message, refreshes the slots, and focuses the inserted slot. The blank pattern is consumed and another can be refilled from ME storage.

Transfer the recipe again after changing a mapping or before encoding another processing pattern. Encoding consumes the transferred key. For a processing pattern you fill out yourself, use the upload button on the intended provider row.

The client option controlling whether encoding populates Provider Search is enabled by default. When disabled, ordinary encoding while upload is off does not rewrite the field. With upload enabled, WCWT still fills and resolves the data required by the upload workflow.

## If Upload Fails

Failure does not silently delete the pattern. It falls back to the editor or local cache according to the client option. Check:

1. The terminal is connected to the correct powered ME network.
2. The provider is online, loaded, and has an empty slot.
3. Mapping Edit used the exact group name shown in the list.
4. The source key belongs to the recipe just transferred from JEI or EMI.
5. If several differently named groups match, narrow the mapping to the exact target name or rename the groups.
6. Press **Reload Mapping** after editing the JSON externally.
