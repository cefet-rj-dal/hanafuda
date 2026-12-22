package br.gpca.hanafuda.players;

import java.util.ArrayList;
import java.util.List;

import br.gpca.hanafuda.kernel.Card;
import br.gpca.hanafuda.kernel.Enums.ErrorList;
import br.gpca.hanafuda.kernel.GameController;
import br.gpca.hanafuda.kernel.Player;
import br.gpca.hanafuda.kernel.Table;

/**
 * Agente Greedy defensivo/bloqueador: prioriza retirar da mesa cartas que
 * ajudariam o oponente a pontuar ou fechar combos/famílias, e descarta cartas
 * com o menor potencial de benefício para o adversário.
 */
public class DefensiveGreedyPlayer extends Player {

    public DefensiveGreedyPlayer(GameController game) {
        super(game);
    }

    @Override
    public void move(Table table, Player otherPlayer) {
        // Parte 1: combinar carta da mão com a mesa priorizando bloqueio do oponente
        Card bestHandCard = null;
        Card bestTableCard = null;
        double bestValue = Double.NEGATIVE_INFINITY;

        int baseScore = getScore();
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

                int myDelta = AiHeuristics.evaluateCardsScore(game, simulated) - baseScore;
                double myProgressDelta = AiHeuristics.yakuProgressScore(game, simulated, oppEarned) - baseProgress;
                double denyTable = AiHeuristics.opponentThreatValue(game, tableCard, otherPlayer, myEarned);
                double denyHand = AiHeuristics.opponentThreatValue(game, handCard, otherPlayer, myEarned);

                double value = (denyTable * 2.2) + (denyHand * 0.6) + (myDelta * 1.0) + (myProgressDelta * 0.4);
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
            Card safestCard = null;
            double lowestRisk = Double.POSITIVE_INFINITY;
            for (int i = 0; i < handSize; i++) {
                Card handCard = hand.getCardByIndex(i);
                double risk = AiHeuristics.discardRisk(game, handCard, myEarned, otherPlayer);
                if (risk < lowestRisk) {
                    lowestRisk = risk;
                    safestCard = handCard;
                }
            }
            if (safestCard == null) {
                safestCard = hand.getCardByIndex(0);
            }
            game.leaveOnTable(this, safestCard);
        }

        // Parte 2: comprar do monte e bloquear a carta mais perigosa da mesa
        Card deckCard = null;
        if (game.buyFromDeck() == ErrorList.Success) {
            deckCard = game.getDeckCard();
        }
        if (deckCard == null) {
            return;
        }

        bestTableCard = null;
        bestValue = Double.NEGATIVE_INFINITY;
        baseScore = getScore();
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

            int myDelta = AiHeuristics.evaluateCardsScore(game, simulated) - baseScore;
            double myProgressDelta = AiHeuristics.yakuProgressScore(game, simulated, oppEarned) - baseProgress;
            double denyTable = AiHeuristics.opponentThreatValue(game, tableCard, otherPlayer, myEarned);

            double value = (denyTable * 2.2) + (myDelta * 1.0) + (myProgressDelta * 0.4);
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
