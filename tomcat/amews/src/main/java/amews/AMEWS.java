package amews;

import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import com.google.gson.Gson;

public class AMEWS extends HttpServlet {
    private static final long serialVersionUID = 1L;

    private String getResult(String json) throws IOException, SQLException {
        Gson gson = new Gson();
        Survey obj = gson.fromJson(json, Survey.class);
        DAOConnect conectar = new DAOConnect();
        try (Connection conn = conectar.createConnection()) {
            DAO dao = new DAO();
            dao.setConn(conn);
            int result = dao.grava(obj);
            return Integer.toString(result);
        }
    }

    @Override
    public void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String text = "0";
        try {
            String json = request.getParameter("json");
            if (json != null) {
                text = getResult(json);
            }
        } catch (SQLException e) {
            text = e.getMessage();
        } finally {
            response.setContentType("text/plain");
            response.setCharacterEncoding("UTF-8");
            response.getWriter().write(text);
        }
    }
}
