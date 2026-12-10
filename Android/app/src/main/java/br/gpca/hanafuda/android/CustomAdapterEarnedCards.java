package br.gpca.hanafuda.android;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;

import java.util.ArrayList;

import br.gpca.hanafuda.kernel.Card;

public class CustomAdapterEarnedCards extends ArrayAdapter<Card> {

    private final LayoutInflater inflater;
    private final int resourceId;
    private final int cardWidthPx;
    private final int cardHeightPx;

    public CustomAdapterEarnedCards(Context context, int resource, ArrayList<Card> objects, int cardWidthPx, int cardHeightPx) {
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
            if (valor >= 0 && valor < CustomAdapter.CARD_DRAWABLES.length) {
                image.setImageResource(CustomAdapter.CARD_DRAWABLES[valor]);
            }
        }

        return convertView;
    }
}
