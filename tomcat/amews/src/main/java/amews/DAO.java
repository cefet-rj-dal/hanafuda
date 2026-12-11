package amews;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class DAO {
    private Connection conn;

    public Connection getConn() {
        return conn;
    }

    public void setConn(Connection aConn) {
        conn = aConn;
    }

    public int grava(Survey gameData) throws SQLException {
        String insertSql = "insert into game(androidversion, androidlanguage, deviceinfo, appversion, day, month, year, hour, minute, "
                + "playerstarted, playername, playerpoints, playercombos, computeralgorithm, computerpoints, computercombos) "
                + "values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement insStapp = conn.prepareStatement(insertSql)) {
            insStapp.setString(1, gameData.androidVersion);
            insStapp.setString(2, gameData.androidLanguage);
            insStapp.setString(3, gameData.deviceInfo);
            insStapp.setString(4, gameData.appVersion);
            insStapp.setInt(5, gameData.day);
            insStapp.setInt(6, gameData.month);
            insStapp.setInt(7, gameData.year);
            insStapp.setInt(8, gameData.hour);
            insStapp.setInt(9, gameData.minute);
            insStapp.setInt(10, gameData.playerStarted);
            insStapp.setString(11, gameData.playerName);
            insStapp.setInt(12, gameData.playerPoints);
            insStapp.setString(13, gameData.playerCombos);
            insStapp.setString(14, gameData.computerAlgorithm);
            insStapp.setInt(15, gameData.computerPoints);
            insStapp.setString(16, gameData.computerCombos);
            insStapp.executeUpdate();
        }

        int position = 1;
        try (PreparedStatement getRank = conn.prepareStatement("select position from v_ranking where playername=?")) {
            getRank.setString(1, gameData.playerName);
            try (ResultSet rs = getRank.executeQuery()) {
                if (rs.next()) {
                    position = rs.getInt("position");
                }
            }
        }
        return position;
    }
}
