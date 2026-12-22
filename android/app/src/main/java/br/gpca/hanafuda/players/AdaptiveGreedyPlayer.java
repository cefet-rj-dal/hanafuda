package br.gpca.hanafuda.players;

import java.util.ArrayList;
import java.util.List;

import br.gpca.hanafuda.kernel.Card;
import br.gpca.hanafuda.kernel.Enums.ErrorList;
import br.gpca.hanafuda.kernel.GameController;
import br.gpca.hanafuda.kernel.Player;
import br.gpca.hanafuda.kernel.Table;

/**
 * Agente Greedy adaptativo: ajusta dinamicamente os pesos entre construção de combos,
 * bloqueio defensivo e maximização de pontos garantidos conforme a fase da partida
 * e a ameaça atual do oponente.
 */
public class AdaptiveGreedyPlayer extends Player {

    public AdaptiveGreedyPlayer(GameController game) {
        super(game);
    }

    @Override
    public void move(Table table, Player otherPlayer) {
        int myScore = getScore();
        int oppScore = otherPlayer.getScore();
        boolean defensiveMode = AiHeuristics.isOpponentThreateningSpecial(otherPlayer)
                || (oppScore - myScore >= 80);
        boolean endgameMode = game.deck.getCardsSize() <= 16;

        double wMyScore;
        double wProgress;
        double wDeny;

        if (defensiveMode) {
            wMyScore = 1.0;
            wProgress = 0.55;
            wDeny = 2.0;
        } else if (endgameMode) {
            wMyScore = 2.0;
            wProgress = 0.40;
            wDeny = 0.85;
        } else {
            // Início/meio de jogo: busca combos fortes mantendo atenção ao oponente
            wMyScore = 1.0;
            wProgress = 1.25;
            wDeny = 0.65;
        }

        // Parte 1: mão -> mesa
        Card bestHandCard = null;
        Card bestTableCard = null;
        double bestValue = Double.NEGATIVE_INFINITY;

        List<Card> myEarned = earnedCards.getCardPack();
        List<Card> oppEarned = otherPlayer.earnedCards.getCardPack();
        double baseProgress = AiHeuristics.yakuProgressScore(game, myEarned, oppEarned);

        int handSize = hand.getCardsSize();
        int tableSize = table.getCardsSize();

        for (int i = 0; i < handSize; i++) {
            Card handCard = hand.getCardByIndex(i);
            for (int j = 0; j < tableSize; j++) {
                Card tableCard = table.getCardByIndex(j);
                if (!game.canMatchFromHand(handCard, tableCard)) {
                    continue;
                }

                List<Card> simulated = new ArrayList<Card>(myEarned.size() + 2);
                simulated.addAll(myEarned);
                simulated.add(handCard);
                simulated.add(tableCard);

                if (AiHeuristics.hasSpecialVictory(game, simulated)) {
                    earnCards(handCard, tableCard);
                    return;
                }

                int myDelta = AiHeuristics.evaluateCardsScore(game, simulated) - myScore;
                double progressDelta = AiHeuristics.yakuProgressScore(game, simulated, oppEarned) - baseProgress;
                double deny = AiHeuristics.opponentThreatValue(game, tableCard, otherPlayer, myEarned);

                double value = (myDelta * wMyScore) + (progressDelta * wProgress) + (deny * wDeny);
                if (value > bestValue) {
                    bestValue = value;
                    bestHandCard = handCard;
                    bestTableCard = tableCard;
                }
            }
        }

        if (bestHandCard != null && bestTableCard != null) {
            earnCards(bestHandCard, bestTableCard);
        } else if (handSize > 0) {
            Card bestDiscard = null;
            double lowestRisk = Double.POSITIVE_INFINITY;
            for (int i = 0; i < handSize; i++) {
                Card handCard = hand.getCardByIndex(i);
                double risk = AiHeuristics.discardRisk(game, handCard, myEarned, otherPlayer);
                if (risk < lowestRisk) {
                    lowestRisk = risk;
                    bestDiscard = handCard;
                }
            }
            if (bestDiscard == null) {
                bestDiscard = hand.getCardByIndex(0);
            }
            game.leaveOnTable(this, bestDiscard);
        }

        // Parte 2: monte -> mesa
        Card deckCard = null;
        if (game.buyFromDeck() == ErrorList.Success) {
            deckCard = game.getDeckCard();
        }
        if (deckCard == null) {
            return;
        }

        bestTableCard = null;
        bestValue = Double.NEGATIVE_INFINITY;
        myScore = getScore();
        myEarned = earnedCards.getCardPack();
        baseProgress = AiHeuristics.yakuProgressScore(game, myEarned, oppEarned);
        tableSize = table.getCardsSize();

        for (int i = 0; i < tableSize; i++) {
            Card tableCard = table.getCardByIndex(i);
            if (!game.canMatchFromDeck(deckCard, tableCard)) {
                continue;
            }

            List<Card> simulated = new ArrayList<Card>(myEarned.size() + 2);
            simulated.addAll(myEarned);
            simulated.add(deckCard);
            simulated.add(tableCard);

            if (AiHeuristics.hasSpecialVictory(game, simulated)) {
                earnDeckCards(deckCard, tableCard);
                return;
            }

            int myDelta = AiHeuristics.evaluateCardsScore(game, simulated) - myScore;
            double progressDelta = AiHeuristics.yakuProgressScore(game, simulated, oppEarned) - baseProgress;
            double deny = AiHeuristics.opponentThreatValue(game, tableCard, otherPlayer, myEarned);

            double value = (myDelta * wMyScore) + (progressDelta * wProgress) + (deny * wDeny);
            if (value > bestValue) {
                bestValue = value;
                bestTableCard = tableCard;
            }
        }

        if (bestTableCard != null) {
            earnDeckCards(deckCard, bestTableCard);
        } else {
            game.leaveOnTable(this, deckCard);
        }
    }
}
