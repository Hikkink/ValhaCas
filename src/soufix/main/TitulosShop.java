package soufix.main;

import java.util.ArrayList;
import java.util.List;
import soufix.client.Player;
import soufix.common.SocketManager;
import soufix.other.Titre;
import soufix.game.World;
import soufix.database.Database;
import soufix.main.Config; // IMPORT FALTANTE

public class TitulosShop {
  public static final List<Titre> titles = new ArrayList<>();
  private static String packet;
  private static String cachedTitlesList = null;

  public static void initPacket() {
    packet = getTitlesList();
  }

  public static void open(Player player, String titulosData) {
    if(player.getFight() == null) {
      player.titulosShop = true;
      SocketManager.send(player, "ECK0|1");
      SocketManager.send(player, "b5" + titulosData);
    }
  }

  private static String getTitlesList() {
    StringBuilder titles = new StringBuilder();

    if (cachedTitlesList != null) {
      return cachedTitlesList;
    }

    for(Titre titre : World.Titre.values()) {
      if(titre != null) {
        titles.append(titre.ID).append(",")
                .append(titre.Content).append(",")
                .append(titre.Color).append(",")
                .append(Config.getInstance().prix_titre).append(",")
                .append("").append(",")
                .append("1").append(";");
      }
    }

    cachedTitlesList = titles.toString();
    return cachedTitlesList;
  }

  public static boolean buyAndAutoEquipTitle(Player player, int titleId) {
    // Verificar si está en combate
    if (player.getFight() != null) {
      SocketManager.send(player, "Im1122;;No puedes comprar títulos en combate");
      return false;
    }

    // Verificar ogrinas/points en lugar de kamas
    if (player.getAccount().getPoints() < Config.getInstance().prix_titre) {
      SocketManager.send(player, "Im1122;;No tienes suficientes puntos para comprar este título");
      return false;
    }

    // Verificar que el título existe
    Titre titre = World.Titre.get(titleId);
    if (titre == null) {
      SocketManager.send(player, "Im1122;;Título no existe");
      return false;
    }

    // Verificar si ya tiene el título
    if (playerHasTitle(player, titleId)) {
      SocketManager.send(player, "Im1122;;Ya tienes este título");
      return false;
    }

    // Realizar la compra con points
    int currentPoints = player.getAccount().getPoints();
    player.getAccount().setPoints(currentPoints - Config.getInstance().prix_titre);
    player.set_title(titleId);
    player.setAllTitle(String.valueOf(titleId));

    try {
      Database.getStatics().getPlayerData().update(player);
      Database.getStatics().getPlayerData().shop_item(player.getName(), player.getAccID(), Config.getInstance().prix_titre, titleId);

      // Actualizar visualización en el mapa
      if (player.getFight() == null) {
        SocketManager.GAME_SEND_ALTER_GM_PACKET(player.getCurMap(), player);
      }

      // Logging de la compra
      Database.getStatics().getPlayerData().shop_item(player.getName(), player.getAccID(), Config.getInstance().prix_titre, titleId);

      SocketManager.send(player, "Im1122;;¡Título comprado y equipado: " + titre.Content + "!");
      SocketManager.send(player, "Im1122;;Te quedan: " + player.getAccount().getPoints() + " puntos");
      return true;
    } catch (Exception e) {
      // Revertir cambios si falla
      player.getAccount().setPoints(currentPoints);
      SocketManager.send(player, "Im1122;;Error al guardar el título");
      return false;
    }
  }

  // Método auxiliar para verificar títulos
  public static boolean playerHasTitle(Player player, int titleId) {
    String allTitles = player.getAllTitle();
    if (allTitles == null || allTitles.isEmpty()) return false;

    for (String title : allTitles.split(",")) {
      if (title.equals(String.valueOf(titleId))) {
        return true;
      }
    }
    return false;
  }
}