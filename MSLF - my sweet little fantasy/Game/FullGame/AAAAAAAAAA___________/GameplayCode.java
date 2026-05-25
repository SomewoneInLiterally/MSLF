package AAAAAAAAAA___________;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

public class GameplayCode {

    // MAP_SRC usado como fallback se o arquivo não for encontrado
    private static final String[] MAP_SRC = new String[] {
        "############################################################",
        "#                                                          #",
        "#                                                          #",
        "#                         ________                         #",
        "#                        |  MARKET|                        #",
        "#                        |________|                        #",
        "#                                                          #",
        "#                                                          #",
        "#                                                          #",
        "#                                                          #",
        "#                                                          #",
        "############################################################"
    };

    // caminho provável do arquivo de mapa dentro do workspace
    private static final Path MAP_FILE = tryPath(
            Paths.get(System.getProperty("user.dir"), "Game", "Models", "MapTest_0.01.txt"),
            Paths.get("d:", "VsCode", "GamesOnVsCode", "MSLF - my sweet little fantasy", "Game", "Models", "MapTest_0.01.txt")
    );

    private static Path tryPath(Path... candidates) {
        for (Path p : candidates) if (Files.exists(p)) return p;
        return candidates[0];
    }

    private static char[][] map;
    private static int MAP_ROWS = 0;
    private static int MAP_COLS = 0;

    // viewport defaults (moved to class level)
    private static final int VIEW_H_DEFAULT = 20;
    private static final int VIEW_W_DEFAULT = 80;
    private static int VIEW_H = VIEW_H_DEFAULT; // será ajustado em runtime para caber no mapa
    private static int VIEW_W = VIEW_W_DEFAULT;

    private static final char WALL = '#';
    private static final char FLOOR = ' ';
    private static final char FRED_CHAR = '`'; // símbolo "menor" de Fred (do arquivo Fred.txt)
    private static final char CLUS_CHAR = '+';  // símbolo "menor" de Clus (do arquivo Clus.txt)
    private static final char OVHO_CHAR = 'O';  // símbolo "menor" de Ovho (do arquivo Ovho.txt)

    private static int[] fredPos = new int[2];
    private static int[] clusPos = new int[]{-1,-1};
    private static int[] ovhoPos = new int[]{-1,-1};

    // posição atualmente seguida pela câmera
    private static int[] focusPos = fredPos;

    private static Fred fred;
    private static Clus clus;
    private static Ovho ovho;

    public static void run() {
        String[] source;
        // tenta carregar o mapa de arquivo
        try {
            if (Files.exists(MAP_FILE)) {
                List<String> lines = Files.readAllLines(MAP_FILE);
                source = lines.toArray(new String[0]);
            } else {
                source = MAP_SRC;
            }
        } catch (IOException e) {
            source = MAP_SRC;
        }

        // construir mapa 2D a partir do source
        MAP_ROWS = source.length;
        int maxCols = 0;
        for (String s : source) if (s != null) maxCols = Math.max(maxCols, s.length());
        MAP_COLS = maxCols;
        map = new char[MAP_ROWS][MAP_COLS];
        for (int r = 0; r < MAP_ROWS; r++) {
            String line = source[r] == null ? "" : source[r];
            for (int c = 0; c < MAP_COLS; c++) {
                char ch = c < line.length() ? line.charAt(c) : ' ';
                // considerar espaços como chão, outro caractere como o próprio (paredes, texto, arte)
                map[r][c] = ch == ' ' ? FLOOR : ch;
            }
        }

        // ajustar viewport para caber no mapa usando defaults
        VIEW_H = Math.min(VIEW_H_DEFAULT, MAP_ROWS);
        VIEW_W = Math.min(VIEW_W_DEFAULT, MAP_COLS);

        // criar Fred, Clus e Ovho
        fred = new Fred();
        clus = new Clus();
        ovho = new Ovho();

        // procurar "casa menor" — primeira linha com "___" que não contenha "MARKET"
        int houseRow = -1;
        int houseCenterC = -1;
        for (int r = 0; r < source.length; r++) {
            String line = source[r] == null ? "" : source[r];
            if (line.toUpperCase().contains("MARKET")) continue;
            int idx = line.indexOf("___");
            if (idx >= 0) {
                houseRow = r;
                // tentar achar centro contínuo de '_' (estende-se à direita)
                int start = idx;
                int end = idx;
                while (end + 1 < line.length() && line.charAt(end + 1) == '_') end++;
                houseCenterC = (start + end) / 2;
                break;
            }
        }

        boolean fredPlaced = false, clusPlaced = false, ovhoPlaced = false;

        if (houseRow >= 0) {
            // linha onde os personagens devem aparecer: logo abaixo da casa
            int placeRow = Math.min(MAP_ROWS - 2, houseRow + 1);
            // colocar três personagens lado a lado centralizados sobre houseCenterC
            int[] offs = new int[]{-2, 0, +2}; // espaçamento: Fred, Clus, Ovho (esquerda -> direita)
            int[] targetsR = new int[3];
            int[] targetsC = new int[3];
            for (int i = 0; i < 3; i++) {
                targetsR[i] = placeRow;
                targetsC[i] = clamp(houseCenterC + offs[i], 0, MAP_COLS - 1);
            }
            // se alguma célula ocupada ou não caminhável, tenta deslocar para esquerda/direita
            for (int i = 0; i < 3; i++) {
                int rr = targetsR[i], cc = targetsC[i];
                if (rr >= 0 && rr < MAP_ROWS && cc >= 0 && cc < MAP_COLS && map[rr][cc] == FLOOR && !isOccupied(rr, cc)) {
                    // boa célula
                } else {
                    // busca pequena janela lateral
                    boolean placed = false;
                    for (int d = 1; d <= 6 && !placed; d++) {
                        int[] tryCs = new int[]{cc - d, cc + d};
                        for (int tc : tryCs) {
                            if (tc >= 0 && tc < MAP_COLS && map[rr][tc] == FLOOR && !isOccupied(rr, tc)) {
                                targetsC[i] = tc;
                                placed = true;
                                break;
                            }
                        }
                    }
                }
            }
            // aplicar posições (Fred = left, Clus = center, Ovho = right)
            fredPos[0] = targetsR[0]; fredPos[1] = targetsC[0]; fredPlaced = true;
            clusPos[0] = targetsR[1]; clusPos[1] = targetsC[1]; clusPlaced = true;
            ovhoPos[0] = targetsR[2]; ovhoPos[1] = targetsC[2]; ovhoPlaced = true;
        }

        // fallback antigo se não foi possível posicionar todos
        if (!fredPlaced || !clusPlaced || !ovhoPlaced) {
            // tenta posicionar no topo (similarly to previous logic)
            int topRows = Math.max(2, MAP_ROWS / 6);
            int fredTargetC = Math.max(1, MAP_COLS / 4);
            int clusTargetC = Math.max(1, MAP_COLS / 2);
            int ovhoTargetC = Math.max(1, (3 * MAP_COLS) / 4);
            for (int r = 1; r <= topRows && (!fredPlaced || !clusPlaced || !ovhoPlaced); r++) {
                for (int dc = -3; dc <= 3 && (!fredPlaced || !clusPlaced || !ovhoPlaced); dc++) {
                    int c;
                    if (!fredPlaced) {
                        c = fredTargetC + dc;
                        if (c >= 0 && c < MAP_COLS && map[r][c] == FLOOR && !isOccupied(r, c)) { fredPos[0] = r; fredPos[1] = c; fredPlaced = true; }
                    }
                    if (!clusPlaced) {
                        c = clusTargetC + dc;
                        if (c >= 0 && c < MAP_COLS && map[r][c] == FLOOR && !isOccupied(r, c)) { clusPos[0] = r; clusPos[1] = c; clusPlaced = true; }
                    }
                    if (!ovhoPlaced) {
                        c = ovhoTargetC + dc;
                        if (c >= 0 && c < MAP_COLS && map[r][c] == FLOOR && !isOccupied(r, c)) { ovhoPos[0] = r; ovhoPos[1] = c; ovhoPlaced = true; }
                    }
                }
            }
            // última garantia: centro simples
            if (!fredPlaced) { fredPos[0] = MAP_ROWS/2; fredPos[1] = MAP_COLS/2; }
            if (!clusPlaced) { clusPos[0] = MAP_ROWS/2; clusPos[1] = Math.max(0, MAP_COLS/2 - 2); }
            if (!ovhoPlaced) { ovhoPos[0] = MAP_ROWS/2; ovhoPos[1] = Math.min(MAP_COLS-1, MAP_COLS/2 + 2); }
        }

        // câmera começa seguindo Fred
        focusPos = fredPos;

        // criar UI Swing
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("MSLF - Fred (setas), Clus (WASD), Ovho (Numpad)");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

            // JTextArea mostra viewport (VIEW_H x VIEW_W)
            JTextArea area = new JTextArea(VIEW_H + 2, VIEW_W);
            area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
            area.setEditable(false);
            area.setFocusable(false); // evita roubar foco do root pane

            frame.getContentPane().setLayout(new BorderLayout());
            frame.getContentPane().add(new JScrollPane(area), BorderLayout.CENTER);

            // instruções pequenas
            JLabel info = new JLabel("Fred: setas (`). Clus: W A S D (+). Ovho: Numpad 8/4/2/6 (O). A câmera segue o personagem que você move.");
            frame.getContentPane().add(info, BorderLayout.SOUTH);

            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);

            // registrar Key Bindings no root pane (WHEN_IN_FOCUSED_WINDOW)
            InputMap im = frame.getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
            ActionMap am = frame.getRootPane().getActionMap();

            // Fred (setas)
            im.put(KeyStroke.getKeyStroke("LEFT"), "fredLeft");
            im.put(KeyStroke.getKeyStroke("RIGHT"), "fredRight");
            im.put(KeyStroke.getKeyStroke("UP"), "fredUp");
            im.put(KeyStroke.getKeyStroke("DOWN"), "fredDown");
            am.put("fredLeft", new MoveAction(area, fredPos, 0, -1));
            am.put("fredRight", new MoveAction(area, fredPos, 0, +1));
            am.put("fredUp", new MoveAction(area, fredPos, -1, 0));
            am.put("fredDown", new MoveAction(area, fredPos, +1, 0));

            // Clus (WASD) -- usar "pressed" para garantir captura no rootPane
            im.put(KeyStroke.getKeyStroke("pressed A"), "clusLeft");
            im.put(KeyStroke.getKeyStroke("pressed D"), "clusRight");
            im.put(KeyStroke.getKeyStroke("pressed W"), "clusUp");
            im.put(KeyStroke.getKeyStroke("pressed S"), "clusDown");
            am.put("clusLeft", new MoveAction(area, clusPos, 0, -1));
            am.put("clusRight", new MoveAction(area, clusPos, 0, +1));
            am.put("clusUp", new MoveAction(area, clusPos, -1, 0));
            am.put("clusDown", new MoveAction(area, clusPos, +1, 0));

            // Ovho (Numpad 8/4/2/6) -- usar "pressed NUMPADx"
            im.put(KeyStroke.getKeyStroke("pressed NUMPAD8"), "ovhoUp");
            im.put(KeyStroke.getKeyStroke("pressed NUMPAD2"), "ovhoDown");
            im.put(KeyStroke.getKeyStroke("pressed NUMPAD4"), "ovhoLeft");
            im.put(KeyStroke.getKeyStroke("pressed NUMPAD6"), "ovhoRight");
            am.put("ovhoUp", new MoveAction(area, ovhoPos, -1, 0));
            am.put("ovhoDown", new MoveAction(area, ovhoPos, +1, 0));
            am.put("ovhoLeft", new MoveAction(area, ovhoPos, 0, -1));
            am.put("ovhoRight", new MoveAction(area, ovhoPos, 0, +1));

            // render inicial
            render(area);

            // garantir foco no frame para que rootPane receba eventos
            frame.requestFocus();
        });
    }

    private static void render(JTextArea area) {
        StringBuilder sb = new StringBuilder();
        sb.append("HP Fred=").append(fred.getHealth()).append("/").append(fred.getMaxHealth())
          .append("  HP Clus=").append(clus.getHealth()).append("/").append(clus.getMaxHealth())
          .append("  HP Ovho=").append(ovho.getHealth()).append("/").append(ovho.getMaxHealth()).append("\n");

        // calcular bounding box dos personagens (apenas posições válidas)
        int minR = Integer.MAX_VALUE, minC = Integer.MAX_VALUE;
        int maxR = Integer.MIN_VALUE, maxC = Integer.MIN_VALUE;
        int[][] poss = { fredPos, clusPos, ovhoPos };
        for (int[] p : poss) {
            if (p == null) continue;
            int r = p[0], c = p[1];
            if (r < 0 || c < 0) continue;
            minR = Math.min(minR, r);
            minC = Math.min(minC, c);
            maxR = Math.max(maxR, r);
            maxC = Math.max(maxC, c);
        }
        if (minR == Integer.MAX_VALUE) { minR = minC = 0; maxR = Math.min(MAP_ROWS-1, VIEW_H-1); maxC = Math.min(MAP_COLS-1, VIEW_W-1); }

        // margem extra ao redor do grupo para não deixar muito colado
        final int MARGIN_R = 4;
        final int MARGIN_C = 8;

        int groupH = (maxR - minR + 1);
        int groupW = (maxC - minC + 1);

        // decidir tamanho do viewport: no mínimo os defaults, mas expande para caber o grupo + margem
        int desiredH = Math.min(MAP_ROWS, Math.max(VIEW_H_DEFAULT, groupH + MARGIN_R));
        int desiredW = Math.min(MAP_COLS, Math.max(VIEW_W_DEFAULT, groupW + MARGIN_C));

        // ajustar VIEW_H/VIEW_W usados para render (mantém valores pequenos se mapa for pequeno)
        int viewH = Math.min(desiredH, MAP_ROWS);
        int viewW = Math.min(desiredW, MAP_COLS);

        // centralizar viewport no grupo (ou na focusPos se preferir)
        int centerR = (minR + maxR) / 2;
        int centerC = (minC + maxC) / 2;
        // se quiser priorizar o personagem em foco, combine ambos (média)
        if (focusPos != null) {
            centerR = (centerR + focusPos[0]) / 2;
            centerC = (centerC + focusPos[1]) / 2;
        }

        int startR = clamp(centerR - viewH / 2, 0, Math.max(0, MAP_ROWS - viewH));
        int startC = clamp(centerC - viewW / 2, 0, Math.max(0, MAP_COLS - viewW));

        for (int r = startR; r < startR + viewH; r++) {
            for (int c = startC; c < startC + viewW; c++) {
                if (r == fredPos[0] && c == fredPos[1]) sb.append(FRED_CHAR);
                else if (r == clusPos[0] && c == clusPos[1]) sb.append(CLUS_CHAR);
                else if (r == ovhoPos[0] && c == ovhoPos[1]) sb.append(OVHO_CHAR);
                else {
                    if (r >= 0 && r < MAP_ROWS && c >= 0 && c < MAP_COLS) {
                        sb.append(map[r][c] == FLOOR ? ' ' : map[r][c]);
                    } else {
                        sb.append(' ');
                    }
                }
            }
            sb.append('\n');
        }
        area.setText(sb.toString());
    }

    private static int[] findString(String token, String[] source) {
        token = token.toUpperCase();
        for (int r = 0; r < source.length; r++) {
            int idx = source[r] == null ? -1 : source[r].toUpperCase().indexOf(token);
            if (idx >= 0) return new int[]{r, idx};
        }
        return null;
    }

    private static boolean canMoveTo(int nr, int nc) {
        if (nr < 0 || nr >= MAP_ROWS || nc < 0 || nc >= MAP_COLS) return false;
        // não permite andar sobre outro personagem
        if (nr == fredPos[0] && nc == fredPos[1]) return false;
        if (nr == clusPos[0] && nc == clusPos[1]) return false;
        if (nr == ovhoPos[0] && nc == ovhoPos[1]) return false;
        return map[nr][nc] == FLOOR;
    }

    private static class MoveAction extends AbstractAction {
        private final int dr, dc;
        private final JTextArea area;
        private final int[] pos;
        MoveAction(JTextArea area, int[] pos, int dr, int dc) { this.area = area; this.pos = pos; this.dr = dr; this.dc = dc; }
        @Override
        public void actionPerformed(ActionEvent e) {
            int nr = pos[0] + dr;
            int nc = pos[1] + dc;
            if (canMoveTo(nr, nc)) {
                pos[0] = nr; pos[1] = nc;
            }
            // atualizar câmera para seguir o personagem que sofreu a ação
            focusPos = pos;
            // cada movimento atualiza tela
            render(area);
        }
    }

    // Adicione o método de utilidade abaixo (no mesmo arquivo, fora de qualquer outro método)
    private static boolean isOccupied(int r, int c) {
        if (r == fredPos[0] && c == fredPos[1]) return true;
        if (r == clusPos[0] && c == clusPos[1]) return true;
        if (r == ovhoPos[0] && c == ovhoPos[1]) return true;
        return false;
    }

    private static int clamp(int v, int a, int b) {
        if (v < a) return a;
        if (v > b) return b;
        return v;
    }
}
