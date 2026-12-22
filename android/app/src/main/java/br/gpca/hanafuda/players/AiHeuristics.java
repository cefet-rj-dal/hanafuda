package br.gpca.hanafuda.players;

import java.util.ArrayList;
import java.util.List;

import br.gpca.hanafuda.kernel.Card;
import br.gpca.hanafuda.kernel.CardPack;
import br.gpca.hanafuda.kernel.Combo;
import br.gpca.hanafuda.kernel.GameController;
import br.gpca.hanafuda.kernel.Player;

/**
 * Heurísticas compartilhadas pelos agentes de IA (progresso de yakus/combos,
 * risco de descarte e avaliação de ameaça do oponente).
 */
final class AiHeuristics {

    private AiHeuristics() {
    }

    static int evaluateCardsScore(GameController game, List<Card> earned) {
        if (earned == null || earned.isEmpty()) {
            return 0;
        }
        int score = 0;
        for (int i = 0; i < earned.size(); i++) {
            score += earned.get(i).ken;
        }
        CardPack pack = packOf(earned);
        for (int i = 0; i < GameController.NUMCOMBOS; i++) {
            Combo combo = game.getComboByIndex(i);
            if (combo.matchCards(pack)) {
                score += combo.getScore();
            }
        }
        return score;
    }

    static boolean hasSpecialVictory(GameController game, List<Card> earned) {
        if (earned == null || earned.isEmpty()) {
            return false;
        }
        CardPack pack = packOf(earned);
        for (int i = 0; i < GameController.NUMCOMBOS; i++) {
            Combo combo = game.getComboByIndex(i);
            if (combo.getScore() >= GameController.MAX_GAME_SCORE && combo.matchCards(pack)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Mede o quão próximo o conjunto de cartas capturadas está de completar combos/yakus
     * ainda alcançáveis (descartando combos já bloqueados pelas cartas capturadas pelo oponente).
     */
    static double yakuProgressScore(GameController game, List<Card> earned, List<Card> opponentEarned) {
        if (earned == null) {
            return 0.0;
        }
        double progress = 0.0;
        for (int i = 0; i < GameController.NUMCOMBOS; i++) {
            Combo combo = game.getComboByIndex(i);
            int minRequired = combo.getMinNumCards();
            int totalComboCards = combo.getCardsSize();
            int owned = 0;
            int blocked = 0;
            for (int j = 0; j < totalComboCards; j++) {
                Card c = combo.getCardByIndex(j);
                if (containsCard(earned, c)) {
                    owned++;
                } else if (opponentEarned != null && containsCard(opponentEarned, c)) {
                    blocked++;
                }
            }
            if (owned == 0) {
                continue;
            }
            int remainingPossible = totalComboCards - blocked;
            if (remainingPossible < minRequired) {
                continue;
            }
            if (owned >= minRequired) {
                progress += combo.getScore();
            } else {
                double ratio = (double) owned / (double) minRequired;
                double weight = combo.getScore() >= GameController.MAX_GAME_SCORE ? 0.55 : 0.35;
                progress += combo.getScore() * ratio * ratio * weight;
                if (owned == minRequired - 1) {
                    progress += combo.getScore() >= GameController.MAX_GAME_SCORE ? 120.0 : 35.0;
                }
            }
        }
        return progress;
    }

    /**
     * Mede o perigo de o oponente capturar esta carta (quanto ela aumenta a pontuação
     * imediata e o progresso de combos/famílias dele).
     */
    static double opponentThreatValue(GameController game, Card card, Player opponent, List<Card> myEarned) {
        if (card == null || opponent == null) {
            return 0.0;
        }
        List<Card> oppCards = opponent.earnedCards.getCardPack();
        int beforeScore = evaluateCardsScore(game, oppCards);
        double beforeProgress = yakuProgressScore(game, oppCards, myEarned);

        List<Card> withCard = new ArrayList<Card>(oppCards.size() + 1);
        withCard.addAll(oppCards);
        withCard.add(card);

        int afterScore = evaluateCardsScore(game, withCard);
        double afterProgress = yakuProgressScore(game, withCard, myEarned);

        double threat = (afterScore - beforeScore) * 1.4 + (afterProgress - beforeProgress) * 1.2 + card.ken * 0.8;

        if (hasSpecialVictory(game, withCard) && !hasSpecialVictory(game, oppCards)) {
            threat += 1200.0;
        }
        if (Card.isAShikoPossibility(card)) {
            threat += 55.0;
        }
        if (Card.isANanatanPossibilty(card)) {
            threat += 35.0;
        }
        if (card.ID == GameController.BOGEYMAN) {
            threat += 65.0;
        }

        int oppFamilyCount = countFamily(oppCards, card.family);
        if (oppFamilyCount >= 2) {
            threat += oppFamilyCount * 22.0;
        }

        return threat;
    }

    /**
     * Estima o risco de descartar uma carta da mão na mesa.
     */
    static double discardRisk(GameController game, Card card, List<Card> myEarned, Player opponent) {
        if (card == null) {
            return 0.0;
        }
        double risk = card.ken * 2.5;
        if (Card.isAShikoPossibility(card)) {
            risk += 60.0;
        }
        if (Card.isANanatanPossibilty(card)) {
            risk += 30.0;
        }
        if (card.ID == GameController.BOGEYMAN) {
            risk += 85.0;
        }
        int myFamilyCount = countFamily(myEarned, card.family);
        if (myFamilyCount >= 2) {
            risk += myFamilyCount * 15.0;
        }
        if (opponent != null) {
            risk += opponentThreatValue(game, card, opponent, myEarned) * 0.65;
        }
        return risk;
    }

    static boolean isOpponentThreateningSpecial(Player opponent) {
        if (opponent == null) {
            return false;
        }
        List<Card> oppCards = opponent.earnedCards.getCardPack();
        int shikoCount = 0;
        int nanatanCount = 0;
        for (int i = 0; i < oppCards.size(); i++) {
            Card c = oppCards.get(i);
            if (Card.isAShikoPossibility(c)) {
                shikoCount++;
            }
            if (Card.isANanatanPossibilty(c)) {
                nanatanCount++;
            }
        }
        return shikoCount >= 2 || nanatanCount >= 4;
    }

    static List<Card> invisibleCards(GameController game, Player self, Player opponent) {
        List<Card> invisible = new ArrayList<Card>();
        List<Card> all = game.cardpack.getCardPack();
        for (int i = 0; i < all.size(); i++) {
            Card c = all.get(i);
            if (!self.hand.contains(c)
                    && !self.earnedCards.contains(c)
                    && !opponent.earnedCards.contains(c)
                    && !game.table.contains(c)) {
                invisible.add(c);
            }
        }
        return invisible;
    }

    static int countFamily(List<Card> cards, int family) {
        if (cards == null) return 0;
        int count = 0;
        for (int i = 0; i < cards.size(); i++) {
            if (cards.get(i).family == family) {
                count++;
            }
        }
        return count;
    }

    static boolean containsCard(List<Card> cards, Card target) {
        if (cards == null || target == null) return false;
        for (int i = 0; i < cards.size(); i++) {
            if (cards.get(i).ID == target.ID) {
                return true;
            }
        }
        return false;
    }

    private static CardPack packOf(List<Card> cards) {
        CardPack pack = new CardPack();
        pack.cards.addAll(cards);
        return pack;
    }
}
