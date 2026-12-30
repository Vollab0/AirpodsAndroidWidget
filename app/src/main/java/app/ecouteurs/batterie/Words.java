package app.ecouteurs.batterie;

/** Tous les textes de l'app. L'anglais est la langue par défaut ; les autres se choisissent dans l'app. */
final class Words {
    static final String[] CODES = {"en", "fr", "es", "de", "it", "pt"};
    static final String[] LANGUAGES = {"English", "Français", "Español", "Deutsch", "Italiano", "Português"};
    private final int n;

    private Words(int n) { this.n = n; }

    static Words of(String code) {
        for (int i = 0; i < CODES.length; i++) if (CODES[i].equals(code)) return new Words(i);
        return new Words(0);
    }

    int index() { return n; }

    /** Dans l'ordre de CODES. */
    private String t(String... all) { return all[n]; }

    // ---- Widget

    /** 0 gauche, 1 droite, 2 boîtier. */
    String name(int i) {
        return i == 0 ? t("Left", "Gauche", "Izquierdo", "Links", "Sinistro", "Esquerdo")
                : i == 1 ? t("Right", "Droite", "Derecho", "Rechts", "Destro", "Direito")
                : t("Case", "Boîtier", "Estuche", "Case", "Custodia", "Estojo");
    }
    String letter(int i) { return i == 0 ? t("L", "G", "I", "L", "S", "E") : t("R", "D", "D", "R", "D", "D"); }
    String percent(int v) { return v + t("%", " %", " %", " %", "%", "%"); }
    String connected() { return t("Connected", "Connectés", "Conectados", "Verbunden", "Connessi", "Conectados"); }
    String notConnected() { return t("Not connected", "Non connectés", "No conectados", "Nicht verbunden", "Non connessi", "Não conectados"); }
    String toSetUp() { return t("Setup needed", "À configurer", "Por configurar", "Einrichten", "Da configurare", "Por configurar"); }
    /** Sur deux lignes, dans le petit widget. */
    String openApp() { return t("Open\nthe app", "Ouvrir\nl’app", "Abrir\nla app", "App\nöffnen", "Apri\nl’app", "Abrir\no app"); }

    // ---- Lecteur d'écran

    String earbuds() { return t("Earbuds", "Écouteurs", "Auriculares", "Ohrhörer", "Auricolari", "Fones"); }
    String unknown() { return t("unknown", "inconnu", "desconocido", "unbekannt", "sconosciuto", "desconhecido"); }
    String charging() { return t("charging", "en charge", "cargando", "lädt", "in carica", "carregando"); }

    // ---- App

    String title() { return t("Battery", "Batterie", "Batería", "Akku", "Batteria", "Bateria"); }
    String allow() { return t("Allow Bluetooth", "Autoriser le Bluetooth", "Permitir Bluetooth", "Bluetooth erlauben", "Consenti Bluetooth", "Permitir Bluetooth"); }
    String allowBackground() { return t("Allow in the background", "Autoriser en arrière-plan", "Permitir en segundo plano", "Im Hintergrund erlauben", "Consenti in background", "Permitir em segundo plano"); }
    String addWidget() { return t("Add the widget", "Ajouter le widget", "Añadir el widget", "Widget hinzufügen", "Aggiungi il widget", "Adicionar o widget"); }
    String keepRunning() { return t("Keep running in the background", "Laisser tourner en arrière-plan", "Mantener activa en segundo plano", "Im Hintergrund weiterlaufen lassen", "Mantieni attiva in background", "Manter ativo em segundo plano"); }
    String changeCenter() { return t("Change the center of the rings", "Changer le centre des anneaux", "Cambiar el centro de los anillos", "Mitte der Ringe ändern", "Cambia il centro degli anelli", "Mudar o centro dos anéis"); }
    String background() { return t("Background transparency", "Transparence du fond", "Transparencia del fondo", "Transparenz des Hintergrunds", "Trasparenza dello sfondo", "Transparência do fundo"); }
    String chooseEarbuds() { return t("Choose my earbuds", "Choisir mes écouteurs", "Elegir mis auriculares", "Meine Ohrhörer auswählen", "Scegli i miei auricolari", "Escolher meus fones"); }
    String language() { return t("Language", "Langue", "Idioma", "Sprache", "Lingua", "Idioma"); }

    String needsBluetooth() { return t("Allow Bluetooth to read the battery of your earbuds.", "Autorise le Bluetooth pour lire la batterie de tes écouteurs.", "Permite el Bluetooth para leer la batería de tus auriculares.", "Erlaube Bluetooth, um den Akkustand deiner Ohrhörer zu lesen.", "Consenti il Bluetooth per leggere la batteria dei tuoi auricolari.", "Permita o Bluetooth para ler a bateria dos seus fones."); }
    String bluetoothOff() { return t("Bluetooth is turned off on this phone.", "Le Bluetooth du téléphone est coupé.", "El Bluetooth del teléfono está desactivado.", "Bluetooth ist auf diesem Handy ausgeschaltet.", "Il Bluetooth del telefono è disattivato.", "O Bluetooth do telefone está desligado."); }
    String searching() { return t("Searching… Open the case near the phone, or put your earbuds in.", "Recherche… Ouvre le boîtier près du téléphone, ou mets tes écouteurs.", "Buscando… Abre el estuche cerca del teléfono o ponte los auriculares.", "Suche läuft… Öffne das Case in der Nähe des Handys oder setze die Ohrhörer ein.", "Ricerca… Apri la custodia vicino al telefono o indossa gli auricolari.", "Procurando… Abra o estojo perto do telefone ou coloque os fones."); }
    String justNow() { return t("Read just now", "Lu à l’instant", "Leído ahora mismo", "Gerade eben gelesen", "Letto adesso", "Lido agora mesmo"); }
    String caseHint() { return t("For the case: open it near the phone with an earbud inside.", "Pour le boîtier : ouvre-le près du téléphone avec un écouteur dedans.", "Para el estuche: ábrelo cerca del teléfono con un auricular dentro.", "Für das Case: Öffne es in der Nähe des Handys mit einem Ohrhörer darin.", "Per la custodia: aprila vicino al telefono con un auricolare dentro.", "Para o estojo: abra-o perto do telefone com um fone dentro."); }

    /** « Dernière lecture : il y a 5 min ». */
    String lastRead(long ms) {
        long min = Math.max(1, ms / 60000), h = min / 60, d = h / 24;
        String ago = d > 0 ? d + t(d == 1 ? " day" : " days", " j", " d", d == 1 ? " Tag" : " Tagen", " g", " d") : h > 0 ? h + t(" h", " h", " h", " Std.", " h", " h") : min + t(" min", " min", " min", " Min.", " min", " min");
        return t("Last read " + ago + " ago", "Dernière lecture : il y a " + ago, "Última lectura: hace " + ago, "Zuletzt gelesen vor " + ago, "Ultima lettura: " + ago + " fa", "Última leitura: há " + ago);
    }

    String addByHand() { return t("Touch and hold the home screen, then tap Widgets.", "Appuie longuement sur l’écran d’accueil, puis Widgets.", "Mantén pulsada la pantalla de inicio y toca Widgets.", "Halte den Startbildschirm gedrückt und tippe auf Widgets.", "Tieni premuta la schermata Home, poi tocca Widget.", "Toque e segure a tela inicial e depois toque em Widgets."); }
    String centerTitle() { return t("Center of the rings", "Au centre des anneaux", "Centro de los anillos", "Mitte der Ringe", "Centro degli anelli", "Centro dos anéis"); }
    String icons() { return t("Icons", "Icônes", "Iconos", "Symbole", "Icone", "Ícones"); }
    String percentage() { return t("Percentage", "Pourcentage", "Porcentaje", "Prozent", "Percentuale", "Porcentagem"); }
    String letters() { return t("Letters L and R", "Lettres G et D", "Letras I y D", "Buchstaben L und R", "Lettere S e D", "Letras E e D"); }
    String models() { return t("3D models", "Modèles 3D", "Modelos 3D", "3D-Modelle", "Modelli 3D", "Modelos 3D"); }
    String backgroundTitle() { return t("Widget background", "Fond du widget", "Fondo del widget", "Widget-Hintergrund", "Sfondo del widget", "Fundo do widget"); }
    String opacity(int v) { return t("Opacity: ", "Opacité : ", "Opacidad: ", "Deckkraft: ", "Opacità: ", "Opacidade: ") + percent(v); }
    String automatic() { return t("Automatic detection", "Détection automatique", "Detección automática", "Automatische Erkennung", "Rilevamento automatico", "Detecção automática"); }
    String myEarbuds() { return t("My earbuds", "Mes écouteurs", "Mis auriculares", "Meine Ohrhörer", "I miei auricolari", "Meus fones"); }
    String apply() { return t("Apply", "Appliquer", "Aplicar", "Übernehmen", "Applica", "Aplicar"); }
    String cancel() { return t("Cancel", "Annuler", "Cancelar", "Abbrechen", "Annulla", "Cancelar"); }
}
