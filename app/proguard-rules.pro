# What R8 must keep in the release build, beyond what Android's own rules and the libraries' rules say.
#
# Nothing, so far. The app looks up no class by its name: the course is read from SQLite with plain
# queries, its JSON by the small reader in content/Json.kt, and there is no serialisation library.
# One thing is found by reflection, and not by the app: Android's library builds AppViewModel through
# its constructor (Application, SavedStateHandle). The library's own rule keeps that constructor
# (lifecycle-viewmodel-savedstate), so none is needed here; a view model with another constructor
# would need one.
# A rule belongs here on the day something is found by name at run time (reflection, a library that
# asks for it), and the shrunk build must then be run on a device again: the tests run the debug build,
# which is not shrunk, and do not see what R8 removes.
