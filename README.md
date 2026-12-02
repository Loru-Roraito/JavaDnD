Any feedback is appreciated.
I don't know much about coding, but I'd like to improve.

Default language is English, but some sections are in italian/english only
Most of the game info has been translated/transcribed by myself, so mistakes are surely present.

Elements not in SRD are not included, unless I included some by mistake. If that has happened, I will make sure to remove them.

As this is my first project in Java, some areas surely contain mistakes. I have benefited from online forums and . As my skills improve, I will make sure to improve the overall quality of the code.
In any case, almost nothing has been blindly copied, I have reviewed everything, bar a few exceptions (marked as such) that I will review.

Some elements, such as spells, are automatically parsed using python, so they may contain errors.

## Custom content

The "Custom Content" tab creates and edits items, backgrounds, feats (and fighting styles), species, lineages, classes, subclasses, spells and features, plus the translations of every text and the rules glossary (tooltips, definitions, aliases, link words).

- **Paste from the web**: copy an element from a source, paste it in the box at the top and press "Fill the fields". Check the fields, then save. Whatever wasn't understood is listed under the Save button.
- **Built-in elements** can be loaded to change them, or as a template: change the ID before saving to save a copy. Deleting a changed built-in element brings the original back.
- **Languages**: names and descriptions are saved in the language the app was started with; the other languages get a copy until they're translated in the Translations section.

Everything is saved in the `.javadnd/custom` folder in your home directory (for example `C:\Users\<you>\.javadnd\custom` or `~/.javadnd/custom`), in files with the same format as the ones in `src/main/resources` (`groups.json`, `items.json`, `spells.json`, `traits.json`, `translations_LANG.properties`, `glossary_LANG.properties`...), so they can also be written by hand or copied into the resources.
In case of duplicate values, the ones in custom take priority. Avoid giving different IDs the same translated name (such as SHIELD=Shield and SPELL_SHIELD=Shield), as that leads to errors.
