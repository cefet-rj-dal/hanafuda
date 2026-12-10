package br.gpca.hanafuda.android;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;

import java.util.ArrayList;

import br.gpca.hanafuda.kernel.Card;

public class CustomAdapter extends ArrayAdapter<Card> {

    public static final int[] CARD_DRAWABLES = {
            R.drawable.card0, R.drawable.card1, R.drawable.card2, R.drawable.card3,
            R.drawable.card4, R.drawable.card5, R.drawable.card6, R.drawable.card7,
            R.drawable.card8, R.drawable.card9, R.drawable.card10, R.drawable.card11,
            R.drawable.card12, R.drawable.card13, R.drawable.card14, R.drawable.card15,
            R.drawable.card16, R.drawable.card17, R.drawable.card18, R.drawable.card19,
            R.drawable.card20, R.drawable.card21, R.drawable.card22, R.drawable.card23,
            R.drawable.card24, R.drawable.card25, R.drawable.card26, R.drawable.card27,
            R.drawable.card28, R.drawable.card29, R.drawable.card30, R.drawable.card31,
            R.drawable.card32, R.drawable.card33, R.drawable.card34, R.drawable.card35,
            R.drawable.card36, R.drawable.card37, R.drawable.card38, R.drawable.card39,
            R.drawable.card40, R.drawable.card41, R.drawable.card42, R.drawable.card43,
            R.drawable.card44, R.drawable.card45, R.drawable.card46, R.drawable.card47
    };

    private final LayoutInflater inflater;
    private final int resourceId;
    private final int cardWidthPx;
    private final int cardHeightPx;

    public CustomAdapter(Context context, int resource, ArrayList<Card> objects, int cardWidthPx, int cardHeightPx) {
        super(context, resource, objects);
        this.inflater = LayoutInflater.from(context);
        this.resourceId = resource;
        this.cardWidthPx = cardWidthPx;
        this.cardHeightPx = cardHeightPx;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        Card card = getItem(position);
        ImageView image;

        if (convertView == null) {
            convertView = inflater.inflate(resourceId, parent, false);
            image = (ImageView) convertView.findViewById(R.id.image);
            convertView.setTag(image);
        } else {
            image = (ImageView) convertView.getTag();
        }

        ViewGroup.LayoutParams lp = image.getLayoutParams();
        if (lp.width != cardWidthPx || lp.height != cardHeightPx) {
            lp.width = cardWidthPx;
            lp.height = cardHeightPx;
            image.setLayoutParams(lp);
        }

        if (card != null) {
            int valor = card.getID();
            if (valor >= 0 && valor < CARD_DRAWABLES.length) {
                image.setImageResource(CARD_DRAWABLES[valor]);
            }
        }

        return convertView;
    }
}
