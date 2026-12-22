package br.gpca.hanafuda.android;

import android.app.Activity;
import android.os.Build;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowMetrics;
import android.widget.Button;
import android.widget.GridView;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Calcula dimensões, espaçamentos e tamanhos de cartas proporcionalmente à
 * resolução real da tela, eliminando a necessidade de múltiplos diretórios layout-*.
 */
public final class ResponsiveLayoutHelper {

    // Proporção real das cartas Hanafuda (78x123 px)
    private static final float CARD_ASPECT_W_OVER_H = 78f / 123f;
    // Proporção da imagem "Escolha o oponente" (616x131 px)
    private static final float TITLE_ASPECT_W_OVER_H = 616f / 131f;
    // Proporção do botão "INICIAR" (300x95 px)
    private static final float START_BTN_ASPECT_W_OVER_H = 300f / 95f;
    // Proporção do personagem chibi (217x309 px)
    private static final float CHIBI_ASPECT_W_OVER_H = 217f / 309f;
    // Proporção da faixa de olhos do oponente (138x50 px)
    private static final float EYES_ASPECT_W_OVER_H = 138f / 50f;

    public static final class GameCardMetrics {
        public final int handCardW;
        public final int handCardH;
        public final int tableCardW;
        public final int tableCardH;
        public final int deckCardW;
        public final int deckCardH;
        public final int earnedCardW;
        public final int earnedCardH;

        public GameCardMetrics(int handCardW, int handCardH,
                               int tableCardW, int tableCardH,
                               int deckCardW, int deckCardH,
                               int earnedCardW, int earnedCardH) {
            this.handCardW = handCardW;
            this.handCardH = handCardH;
            this.tableCardW = tableCardW;
            this.tableCardH = tableCardH;
            this.deckCardW = deckCardW;
            this.deckCardH = deckCardH;
            this.earnedCardW = earnedCardW;
            this.earnedCardH = earnedCardH;
        }
    }

    private ResponsiveLayoutHelper() {
    }

    private static DisplayMetrics getMetrics(Activity activity) {
        DisplayMetrics dm = new DisplayMetrics();
        activity.getWindowManager().getDefaultDisplay().getMetrics(dm);
        return dm;
    }

    /**
     * Retorna {largura, altura} úteis já descontando barras do sistema e recorte de câmera
     * (evita estouro e corte da mesa em Android 15/16 com edge-to-edge obrigatório).
     */
    private static int[] getUsableScreenSize(Activity activity, DisplayMetrics dm) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowMetrics wm = activity.getWindowManager().getCurrentWindowMetrics();
            android.graphics.Rect bounds = wm.getBounds();
            android.graphics.Insets sys = wm.getWindowInsets().getInsetsIgnoringVisibility(
                    WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            int w = Math.max(1, bounds.width() - sys.left - sys.right);
            int h = Math.max(1, bounds.height() - sys.top - sys.bottom);
            return new int[]{w, h};
        }
        return new int[]{dm.widthPixels, dm.heightPixels};
    }

    private static int dp(DisplayMetrics dm, float valueDp) {
        return Math.max(1, Math.round(valueDp * dm.density));
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static int[] fitCard(int maxW, int maxH) {
        int hFromW = Math.round(maxW / CARD_ASPECT_W_OVER_H);
        int w;
        int h;
        if (hFromW <= maxH) {
            w = maxW;
            h = hFromW;
        } else {
            h = maxH;
            w = Math.round(maxH * CARD_ASPECT_W_OVER_H);
        }
        return new int[]{Math.max(8, w), Math.max(12, h)};
    }

    /**
     * Ajusta a tela inicial de escolha de oponente (opponent.xml).
     */
    public static void applyOpponentLayout(Activity activity) {
        DisplayMetrics dm = getMetrics(activity);
        int[] usableSize = getUsableScreenSize(activity, dm);
        int screenW = usableSize[0];
        int screenH = usableSize[1];
        int sidePad = Math.round(screenW * 0.05f);
        int topPad = Math.round(screenH * 0.06f);
        int bottomPad = Math.round(screenH * 0.04f);

        View root = activity.findViewById(R.id.opponentRoot);
        if (root != null) {
            applySafePadding(root, sidePad, topPad, sidePad, bottomPad);
        }

        int contentW = screenW - (sidePad * 2);

        // Título "Escolha o oponente"
        ImageView titleImg = (ImageView) activity.findViewById(R.id.imageView);
        if (titleImg != null) {
            int titleW = Math.min(contentW, Math.round(screenW * 0.88f));
            int titleH = Math.round(titleW / TITLE_ASPECT_W_OVER_H);
            int maxTitleH = Math.round(screenH * 0.14f);
            if (titleH > maxTitleH) {
                titleH = maxTitleH;
                titleW = Math.round(titleH * TITLE_ASPECT_W_OVER_H);
            }
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) titleImg.getLayoutParams();
            lp.width = titleW;
            lp.height = titleH;
            lp.topMargin = Math.round(screenH * 0.06f);
            titleImg.setLayoutParams(lp);
        }

        // Botões < e > com área mínima confortável de 48dp
        int arrowSize = clamp(Math.round(screenW * 0.13f), dp(dm, 48), dp(dm, 76));
        ImageButton btBack = (ImageButton) activity.findViewById(R.id.btback);
        ImageButton btNext = (ImageButton) activity.findViewById(R.id.btnext);
        if (btBack != null) {
            ViewGroup.LayoutParams lp = btBack.getLayoutParams();
            lp.width = arrowSize;
            lp.height = arrowSize;
            btBack.setLayoutParams(lp);
        }
        if (btNext != null) {
            ViewGroup.LayoutParams lp = btNext.getLayoutParams();
            lp.width = arrowSize;
            lp.height = arrowSize;
            btNext.setLayoutParams(lp);
        }

        // Personagem central
        ImageView imgOpp = (ImageView) activity.findViewById(R.id.imgopp);
        if (imgOpp != null) {
            int maxCharW = Math.max(dp(dm, 100), contentW - (arrowSize * 2) - dp(dm, 24));
            int maxCharH = Math.round(screenH * 0.34f);
            int charH = maxCharH;
            int charW = Math.round(charH * CHIBI_ASPECT_W_OVER_H);
            if (charW > maxCharW) {
                charW = maxCharW;
                charH = Math.round(charW / CHIBI_ASPECT_W_OVER_H);
            }
            ViewGroup.LayoutParams lp = imgOpp.getLayoutParams();
            lp.width = charW;
            lp.height = charH;
            imgOpp.setLayoutParams(lp);
        }

        // Linha com nome do avatar e botão de info dos algoritmos
        View infoRow = activity.findViewById(R.id.opponentInfoRow);
        if (infoRow != null && infoRow.getLayoutParams() instanceof LinearLayout.LayoutParams) {
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) infoRow.getLayoutParams();
            lp.topMargin = Math.round(screenH * 0.015f);
            infoRow.setLayoutParams(lp);
        }
        TextView tvAlgorithm = (TextView) activity.findViewById(R.id.tvAlgorithm);
        if (tvAlgorithm != null) {
            float algoTextPx = clamp(Math.round(screenW * 0.052f), dp(dm, 15), dp(dm, 24));
            tvAlgorithm.setTextSize(TypedValue.COMPLEX_UNIT_PX, algoTextPx);
        }
        ImageButton btAlgoInfo = (ImageButton) activity.findViewById(R.id.btAlgorithmInfo);
        if (btAlgoInfo != null) {
            int infoSize = clamp(Math.round(screenW * 0.10f), dp(dm, 38), dp(dm, 52));
            ViewGroup.LayoutParams lp = btAlgoInfo.getLayoutParams();
            lp.width = infoSize;
            lp.height = infoSize;
            btAlgoInfo.setLayoutParams(lp);
        }

        // Botão "INICIAR"
        Button btStart = (Button) activity.findViewById(R.id.btstartGame);
        if (btStart != null) {
            int btnW = Math.min(contentW, Math.round(screenW * 0.86f));
            int btnH = Math.round(btnW / START_BTN_ASPECT_W_OVER_H);
            int maxBtnH = Math.round(screenH * 0.11f);
            if (btnH > maxBtnH) {
                btnH = maxBtnH;
                btnW = Math.round(btnH * START_BTN_ASPECT_W_OVER_H);
            }
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) btStart.getLayoutParams();
            lp.width = btnW;
            lp.height = btnH;
            lp.topMargin = Math.round(screenH * 0.015f);
            btStart.setLayoutParams(lp);
        }
    }

    /**
     * Ajusta a tela principal do jogo (game.xml) e devolve as dimensões em px
     * para cada tipo de carta (mão, mesa, baralho e cartas ganhas).
     */
    public static GameCardMetrics applyGameLayout(Activity activity) {
        DisplayMetrics dm = getMetrics(activity);
        int[] usableSize = getUsableScreenSize(activity, dm);
        int screenW = usableSize[0];
        int screenH = usableSize[1];

        int hPad = Math.round(screenW * 0.015f);
        int vPad = Math.round(screenH * 0.015f);
        View root = activity.findViewById(R.id.linear);
        if (root != null) {
            applySafePadding(root, hPad, vPad, hPad, vPad);
        }

        int usableW = screenW - (hPad * 2);
        int usableH = screenH - (vPad * 2);

        // Divisão vertical proporcional (total = 100% da altura útil)
        int scoreBarH = Math.max(dp(dm, 22), Math.round(usableH * 0.042f));
        int earnedRowH = Math.max(dp(dm, 24), Math.round(usableH * 0.052f));
        int handRowH = Math.max(dp(dm, 48), Math.round(usableH * 0.125f));
        int usedH = (scoreBarH * 2) + (earnedRowH * 8) + (handRowH * 2);
        int centerH = Math.max(dp(dm, 110), usableH - usedH);

        // Barras de pontuação
        setHeight(activity.findViewById(R.id.barComputerScore), scoreBarH);
        setHeight(activity.findViewById(R.id.barPlayerScore), scoreBarH);

        float scoreTextPx = clamp(Math.round(scoreBarH * 0.56f), dp(dm, 11), dp(dm, 20));
        float comboTextPx = clamp(Math.round(scoreBarH * 0.46f), dp(dm, 10), dp(dm, 16));
        setTextSizePx(activity.findViewById(R.id.TextView02), scoreTextPx);
        setTextSizePx(activity.findViewById(R.id.scorecomputer), scoreTextPx);
        setTextSizePx(activity.findViewById(R.id.comboscomputer), comboTextPx);
        setTextSizePx(activity.findViewById(R.id.TextView01), scoreTextPx);
        setTextSizePx(activity.findViewById(R.id.scoreplayer), scoreTextPx);
        setTextSizePx(activity.findViewById(R.id.combosplayer), comboTextPx);

        ImageView eyes = (ImageView) activity.findViewById(R.id.androidAI);
        if (eyes != null) {
            int eyesH = Math.max(dp(dm, 16), Math.round(scoreBarH * 0.85f));
            int eyesW = Math.round(eyesH * EYES_ASPECT_W_OVER_H);
            ViewGroup.LayoutParams lp = eyes.getLayoutParams();
            lp.width = eyesW;
            lp.height = eyesH;
            eyes.setLayoutParams(lp);
        }

        // Faixas de cartas ganhas (computador e jogador)
        int labelW = Math.max(dp(dm, 24), Math.round(usableW * 0.07f));
        float labelTextPx = clamp(Math.round(earnedRowH * 0.46f), dp(dm, 10), dp(dm, 16));
        int[] labelIds = {
                R.id.textView1, R.id.textView2, R.id.textView3, R.id.textView4,
                R.id.textView5, R.id.textView6, R.id.textView7, R.id.textView8
        };
        for (int id : labelIds) {
            TextView tv = (TextView) activity.findViewById(id);
            if (tv != null) {
                ViewGroup.LayoutParams lp = tv.getLayoutParams();
                lp.width = labelW;
                lp.height = earnedRowH;
                tv.setLayoutParams(lp);
                tv.setTextSize(TypedValue.COMPLEX_UNIT_PX, labelTextPx);
            }
        }

        int earnedGridW = usableW - labelW;
        int earnedCols = 12;
        int earnedCellMaxW = Math.max(8, (earnedGridW / earnedCols) - dp(dm, 1));
        int earnedCellMaxH = Math.max(12, earnedRowH - dp(dm, 2));
        int[] earnedCard = fitCard(earnedCellMaxW, earnedCellMaxH);

        int[] earnedGridIds = {
                R.id.ko, R.id.tan, R.id.tane, R.id.kasu,
                R.id.kop, R.id.tanp, R.id.tanep, R.id.kasup
        };
        for (int id : earnedGridIds) {
            GridView gv = (GridView) activity.findViewById(id);
            if (gv != null) {
                setHeight(gv, earnedRowH);
                gv.setNumColumns(earnedCols);
                gv.setColumnWidth(earnedCard[0]);
            }
        }

        // Mão do computador e do jogador (8 cartas)
        int handCols = 8;
        int handSpacing = dp(dm, 2);
        int handCellMaxW = Math.max(12, (usableW - handSpacing * (handCols - 1)) / handCols);
        int handCellMaxH = Math.max(18, handRowH - dp(dm, 4));
        int[] handCard = fitCard(handCellMaxW, handCellMaxH);

        GridView computerHand = (GridView) activity.findViewById(R.id.computer);
        if (computerHand != null) {
            setHeight(computerHand, handRowH);
            computerHand.setNumColumns(handCols);
            computerHand.setHorizontalSpacing(handSpacing);
            computerHand.setColumnWidth(handCard[0]);
        }

        GridView playerHand = (GridView) activity.findViewById(R.id.player);
        if (playerHand != null) {
            setHeight(playerHand, handRowH);
            playerHand.setNumColumns(handCols);
            playerHand.setHorizontalSpacing(handSpacing);
            playerHand.setColumnWidth(handCard[0]);
        }

        // Área central: Mesa (76%) + Coluna lateral Baralho/Descarte (24%)
        View centerArea = activity.findViewById(R.id.linearh);
        if (centerArea != null && centerArea.getLayoutParams() instanceof LinearLayout.LayoutParams) {
            LinearLayout.LayoutParams clp = (LinearLayout.LayoutParams) centerArea.getLayoutParams();
            clp.height = 0;
            clp.weight = 1f;
            centerArea.setLayoutParams(clp);
        }

        int tableW = Math.round(usableW * 0.76f);
        int sideW = usableW - tableW;

        int tableCols = 6;
        int tableSpacingH = dp(dm, 3);
        int tableSpacingV = dp(dm, 8);
        int tablePad = dp(dm, 6);
        int tableAvailW = Math.max(60, tableW - (tablePad * 2) - tableSpacingH * (tableCols - 1));
        int tableAvailH = Math.max(60, centerH - (tablePad * 2) - tableSpacingV);
        int[] tableCard = fitCard(tableAvailW / tableCols, tableAvailH / 2);

        // Garante que a carta da mesa e do monte tenham o mesmo tamanho que as da mão (ou caibam na mesa)
        int unifiedW = Math.min(tableCard[0], handCard[0]);
        int unifiedH = Math.min(tableCard[1], handCard[1]);
        int[] unifiedCard = fitCard(unifiedW, unifiedH);
        tableCard[0] = unifiedCard[0];
        tableCard[1] = unifiedCard[1];

        GridView tableGrid = (GridView) activity.findViewById(R.id.table);
        if (tableGrid != null) {
            ViewGroup.LayoutParams lp = tableGrid.getLayoutParams();
            lp.width = tableW;
            lp.height = ViewGroup.LayoutParams.MATCH_PARENT;
            tableGrid.setLayoutParams(lp);
            tableGrid.setPadding(tablePad, tablePad, tablePad, tablePad);
            tableGrid.setNumColumns(tableCols);
            tableGrid.setHorizontalSpacing(tableSpacingH);
            tableGrid.setVerticalSpacing(tableSpacingV);
            tableGrid.setColumnWidth(tableCard[0]);
        }

        View sideColumn = activity.findViewById(R.id.sideColumn);
        if (sideColumn != null) {
            ViewGroup.LayoutParams lp = sideColumn.getLayoutParams();
            lp.width = sideW;
            lp.height = ViewGroup.LayoutParams.MATCH_PARENT;
            sideColumn.setLayoutParams(lp);
            sideColumn.setPadding(tablePad, tablePad, tablePad, tablePad);
        }

        // Baralho com o mesmo tamanho das demais cartas, alinhado à 1ª linha da mesa;
        // botão "Colocar na mesa" com o mesmo espaçamento vertical (tableSpacingV)
        // e a mesma altura e posição Y da 2ª linha de cartas da mesa.
        int[] deckCard = new int[]{tableCard[0], tableCard[1]};
        int discardH = tableCard[1];

        GridView deckGrid = (GridView) activity.findViewById(R.id.deck);
        if (deckGrid != null) {
            ViewGroup.LayoutParams lp = deckGrid.getLayoutParams();
            lp.width = deckCard[0];
            lp.height = deckCard[1];
            deckGrid.setLayoutParams(lp);
            deckGrid.setNumColumns(1);
            deckGrid.setColumnWidth(deckCard[0]);
        }

        Button discardBtn = (Button) activity.findViewById(R.id.descartzone);
        if (discardBtn != null) {
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) discardBtn.getLayoutParams();
            lp.width = ViewGroup.LayoutParams.MATCH_PARENT;
            lp.height = discardH;
            lp.topMargin = tableSpacingV;
            discardBtn.setLayoutParams(lp);
            float btnTextPx = clamp(Math.round(sideW * 0.13f), dp(dm, 10), dp(dm, 15));
            discardBtn.setTextSize(TypedValue.COMPLEX_UNIT_PX, btnTextPx);
        }

        return new GameCardMetrics(
                handCard[0], handCard[1],
                tableCard[0], tableCard[1],
                deckCard[0], deckCard[1],
                earnedCard[0], earnedCard[1]
        );
    }

    /**
     * Ajusta a tela de vencedor (show_winner.xml).
     */
    public static void applyWinnerLayout(Activity activity) {
        DisplayMetrics dm = getMetrics(activity);
        int[] usableSize = getUsableScreenSize(activity, dm);
        int screenW = usableSize[0];
        int screenH = usableSize[1];
        int sidePad = Math.round(screenW * 0.06f);
        int topPad = Math.round(screenH * 0.14f);
        int bottomPad = Math.round(screenH * 0.04f);

        View root = activity.findViewById(R.id.winnerRoot);
        if (root != null) {
            applySafePadding(root, sidePad, topPad, sidePad, bottomPad);
        }

        setTextSizePx(activity.findViewById(R.id.textView1),
                clamp(Math.round(screenW * 0.075f), dp(dm, 22), dp(dm, 40)));
        setTextSizePx(activity.findViewById(R.id.winner),
                clamp(Math.round(screenW * 0.095f), dp(dm, 26), dp(dm, 48)));
        setTextSizePx(activity.findViewById(R.id.position),
                clamp(Math.round(screenW * 0.048f), dp(dm, 15), dp(dm, 26)));

        float labelPx = clamp(Math.round(screenW * 0.052f), dp(dm, 16), dp(dm, 28));
        float scorePx = clamp(Math.round(screenW * 0.072f), dp(dm, 22), dp(dm, 38));
        float winnerComboPx = clamp(Math.round(screenW * 0.036f), dp(dm, 12), dp(dm, 20));
        setTextSizePx(activity.findViewById(R.id.textView3), labelPx);
        setTextSizePx(activity.findViewById(R.id.textView2), labelPx);
        setTextSizePx(activity.findViewById(R.id.player), labelPx);
        setTextSizePx(activity.findViewById(R.id.scorepc), scorePx);
        setTextSizePx(activity.findViewById(R.id.scplay), scorePx);
        setTextSizePx(activity.findViewById(R.id.combosPc), winnerComboPx);
        setTextSizePx(activity.findViewById(R.id.combosPlayer), winnerComboPx);

        Button btCont = (Button) activity.findViewById(R.id.btcont);
        if (btCont != null) {
            btCont.setTextSize(TypedValue.COMPLEX_UNIT_PX,
                    clamp(Math.round(screenW * 0.045f), dp(dm, 14), dp(dm, 24)));
            ViewGroup.LayoutParams lp = btCont.getLayoutParams();
            lp.width = clamp(Math.round(screenW * 0.38f), dp(dm, 120), dp(dm, 220));
            lp.height = clamp(Math.round(screenH * 0.068f), dp(dm, 44), dp(dm, 64));
            btCont.setLayoutParams(lp);
        }

        ImageView chibi = (ImageView) activity.findViewById(R.id.AIandroid);
        if (chibi != null) {
            int chibiH = Math.round(screenH * 0.21f);
            int chibiW = Math.round(chibiH * CHIBI_ASPECT_W_OVER_H);
            ViewGroup.LayoutParams lp = chibi.getLayoutParams();
            lp.width = chibiW;
            lp.height = chibiH;
            chibi.setLayoutParams(lp);
        }

        ImageView closeBtn = (ImageView) activity.findViewById(R.id.imageView1);
        if (closeBtn != null) {
            int closeSize = clamp(Math.round(screenW * 0.12f), dp(dm, 40), dp(dm, 64));
            ViewGroup.LayoutParams lp = closeBtn.getLayoutParams();
            lp.width = closeSize;
            lp.height = closeSize;
            closeBtn.setLayoutParams(lp);
        }
    }

    private static void applySafePadding(View root, final int left, final int top, final int right, final int bottom) {
        root.setPadding(left, top, right, bottom);
        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                int insetLeft;
                int insetTop;
                int insetRight;
                int insetBottom;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    android.graphics.Insets sys = insets.getInsets(
                            WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                    insetLeft = sys.left;
                    insetTop = sys.top;
                    insetRight = sys.right;
                    insetBottom = sys.bottom;
                } else {
                    insetLeft = insets.getSystemWindowInsetLeft();
                    insetTop = insets.getSystemWindowInsetTop();
                    insetRight = insets.getSystemWindowInsetRight();
                    insetBottom = insets.getSystemWindowInsetBottom();
                }
                v.setPadding(left + insetLeft, top + insetTop, right + insetRight, bottom + insetBottom);
                return insets;
            }
        });
        root.requestApplyInsets();
    }

    private static void setHeight(View view, int heightPx) {
        if (view == null) return;
        ViewGroup.LayoutParams lp = view.getLayoutParams();
        lp.height = heightPx;
        view.setLayoutParams(lp);
    }

    private static void setTextSizePx(View view, float textPx) {
        if (view instanceof TextView) {
            ((TextView) view).setTextSize(TypedValue.COMPLEX_UNIT_PX, textPx);
        }
    }
}
